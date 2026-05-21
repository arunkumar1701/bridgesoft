package com.bridgesoft.service;

import com.bridgesoft.dto.AiChatRequest;
import com.bridgesoft.dto.AiChatResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.auth.oauth2.GoogleCredentials;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Service
public class AiService {
    private static final Logger logger = LoggerFactory.getLogger(AiService.class);
    private static final String CLOUD_PLATFORM_SCOPE = "https://www.googleapis.com/auth/cloud-platform";

    private final PolicyEngine policyEngine;
    private final AiToolRegistry toolRegistry;
    private final ApprovalService approvalService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${gcp.project:bridgesoft}")
    private String gcpProject;

    @Value("${gcp.region:us-central1}")
    private String gcpRegion;

    @Value("${gcp.vertex.model:gemini-1.5-flash}")
    private String geminiModel;

    @Value("${gcp.vertex.enabled:false}")
    private boolean vertexEnabled;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${gemini.api.model:gemini-1.5-flash}")
    private String geminiApiModel;

    public AiService(PolicyEngine policyEngine, 
                     AiToolRegistry toolRegistry, 
                     ApprovalService approvalService,
                     ObjectMapper objectMapper) {
        this.policyEngine = policyEngine;
        this.toolRegistry = toolRegistry;
        this.approvalService = approvalService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    }

    @PostConstruct
    void logInitialization() {
        logger.info("[AiService] Initialized: project={}, region={}, model={}, vertexEnabled={}, hasGeminiApiKey={}, registeredTools={}",
            gcpProject, gcpRegion, geminiModel, vertexEnabled, (geminiApiKey != null && !geminiApiKey.isBlank()), toolRegistry.describeTools());
    }

    public AiChatResponse processMessage(AiChatRequest request) {
        logger.info("[AiService] Incoming request: messageLength={}, role={}, contextKeys={}",
            request.getMessage() != null ? request.getMessage().length() : 0,
            request.getRole(),
            request.getContext() != null ? request.getContext().keySet() : "[]");
        
        try {
            // Get current user
            String currentUser = getCanonicalUser();
            String userRole = extractUserRole();
            
            logger.debug("[AiService] User: {}, Role: {}", currentUser, userRole);

            // Parse the AI response from the request to determine action
            String detectedAction = detectAction(request.getMessage());
            logger.info("[AiService] Selected AI tool/action: {}", detectedAction);

            // Build context
            Map<String, Object> context = new HashMap<>(request.getContext() != null ? request.getContext() : Map.of());
            context.put("userId", currentUser);
            context.put("userRole", userRole);
            context.putIfAbsent("tenant", "default");
            context.putIfAbsent("user", currentUser);
            context.putIfAbsent("resource", detectedAction != null ? detectedAction : "chat");
            context.putIfAbsent("deviceContext", Map.of());

            // Evaluate policy
            PolicyEngine.PolicyEvaluationResult policyResult = policyEngine.evaluate(currentUser, detectedAction, context);
            logger.info("[AiService] Policy evaluation result: allowed={}, riskLevel={}, requiresApproval={}, reason={}",
                policyResult.isAllowed(), policyResult.getRiskLevel(), policyResult.isRequiresApproval(), policyResult.getReason());

            if (!policyResult.isAllowed()) {
                AiChatResponse response = new AiChatResponse("Action not allowed: " + policyResult.getReason());
                response.setRiskLevel(policyResult.getRiskLevel());
                response.setStatus("DENIED");
                response.setSuggestedAction(detectedAction);
                response.setReasoning(policyResult.getReason());
                return response;
            }

            String aiResponse = callGeminiModel(request.getMessage());
            logger.info("[AiService] Gemini response: {}", aiResponse);

            AiChatResponse response = new AiChatResponse(aiResponse);
            response.setRiskLevel(policyResult.getRiskLevel());
            response.setSuggestedAction(detectedAction);
            response.setReasoning(policyResult.getReason());

            // If action requires approval, create approval request
            if (policyResult.isRequiresApproval() && !"GET_USERS".equals(detectedAction) && !"GET_AUDIT_LOGS".equals(detectedAction)) {
                String approvalId = approvalService.createApprovalRequest(detectedAction, context);
                response.setApprovalId(approvalId);
                response.setStatus("AWAITING_APPROVAL");
                logger.info("[AiService] Approval workflow result: approvalId={}, status={}", approvalId, response.getStatus());
                return response;
            }

            // Execute tool if allowed and no approval required
            if (detectedAction != null && !detectedAction.isEmpty()) {
                AiToolRegistry.AiTool tool = toolRegistry.getTool(detectedAction);
                if (tool != null) {
                    logger.info("[AiService] Executing tool: {}", detectedAction);
                    Object result = tool.execute(context);
                    response.setExecutionResult(toResultMap(result));
                    response.setStatus("EXECUTED");
                    logger.info("[AiService] Tool execution result: action={}, result={}", detectedAction, result);
                } else {
                    response.setStatus("ERROR");
                    response.setErrorCode("TOOL_NOT_FOUND");
                    response.setResponse("No governance tool is registered for action: " + detectedAction);
                    logger.warn("[AiService] Final execution status: status={}, action={}, reason=tool not found",
                        response.getStatus(), detectedAction);
                    return response;
                }
            } else {
                response.setStatus("COMPLETED");
            }

            if (response.getStatus() == null) {
                response.setStatus("COMPLETED");
            }
            logger.info("[AiService] Final execution status: status={}, action={}, risk={}, errorCode={}",
                response.getStatus(), detectedAction, response.getRiskLevel(), response.getErrorCode());
            return response;

        } catch (Exception e) {
            logger.error("[AiService] ERROR processing message", e);
            AiChatResponse response = new AiChatResponse("AI governance execution failed: " + safeMessage(e));
            response.setStatus("ERROR");
            response.setRiskLevel("HIGH");
            response.setErrorCode("AI_PIPELINE_ERROR");
            response.setErrorDetails(Map.of(
                "exception", e.getClass().getName(),
                "message", safeMessage(e)
            ));
            logger.info("[AiService] Final execution status: status={}, errorCode={}",
                response.getStatus(), response.getErrorCode());
            return response;
        }
    }

    private String callGeminiModel(String message) {
        logger.info("[AiService] Calling Gemini model: project={}, region={}, model={}, vertexEnabled={}, hasGeminiApiKey={}, messageLength={}",
            gcpProject, gcpRegion, geminiModel, vertexEnabled, (geminiApiKey != null && !geminiApiKey.isBlank()), message != null ? message.length() : 0);
        
        try {
            // Priority 1: Google AI Studio (Free tier)
            if (geminiApiKey != null && !geminiApiKey.isBlank()) {
                logger.info("[AiService] Using Google AI Studio (Free Tier) with model={}", geminiApiModel);
                String endpoint = String.format(
                    "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s",
                    geminiApiModel, geminiApiKey);
                
                Map<String, Object> payload = Map.of(
                    "contents", List.of(Map.of(
                        "parts", List.of(Map.of("text", message))
                    ))
                );
                
                String body = objectMapper.writeValueAsString(payload);
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                logger.info("[AiService] Google AI Studio API response: httpStatus={}, bodyLength={}",
                    response.statusCode(), response.body() != null ? response.body().length() : 0);
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    logger.error("[AiService] Google AI Studio API error response: {}", response.body());
                    throw new IllegalStateException("Google AI Studio API returned HTTP " + response.statusCode());
                }
                String text = extractGeminiText(response.body());
                logger.info("[AiService] Google AI Studio Gemini model accessible and returned textLength={}", text.length());
                return text;
            }

            // Priority 2: Vertex AI (Paid tier)
            if (vertexEnabled) {
                validateVertexConfiguration();
                GoogleCredentials credentials = GoogleCredentials.getApplicationDefault()
                    .createScoped(List.of(CLOUD_PLATFORM_SCOPE));
                credentials.refreshIfExpired();
                logger.info("[AiService] Vertex AI credentials loaded: credentialType={}, tokenPresent={}, tokenExpiry={}",
                    credentials.getClass().getSimpleName(),
                    credentials.getAccessToken() != null,
                    credentials.getAccessToken() != null ? credentials.getAccessToken().getExpirationTime() : null);

                String endpoint = String.format(
                    "https://%s-aiplatform.googleapis.com/v1/projects/%s/locations/%s/publishers/google/models/%s:generateContent",
                    gcpRegion, gcpProject, gcpRegion, geminiModel);
                Map<String, Object> payload = Map.of(
                    "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", message))
                    ))
                );
                String body = objectMapper.writeValueAsString(payload);
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + credentials.getAccessToken().getTokenValue())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                logger.info("[AiService] Gemini API response: httpStatus={}, bodyLength={}",
                    response.statusCode(), response.body() != null ? response.body().length() : 0);
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    logger.error("[AiService] Gemini API error response: {}", response.body());
                    throw new IllegalStateException("Gemini API returned HTTP " + response.statusCode());
                }
                String text = extractGeminiText(response.body());
                logger.info("[AiService] Gemini model accessible and returned textLength={}", text.length());
                return text;
            }

            // Priority 3: Local Fallback
            logger.warn("[AiService] Both Google AI Studio and Vertex AI are disabled; using local governance response.");
            return localGeminiFallback(message);
        } catch (Exception e) {
            logger.error("[AiService] ERROR calling Gemini model", e);
            throw new IllegalStateException("Gemini call failed: " + safeMessage(e), e);
        }
    }

    private String detectAction(String message) {
        logger.debug("[AiService] Detecting action from message: {}", message);
        
        if (message == null || message.isBlank()) {
            return null;
        }
        message = message.toLowerCase();
        
        if (message.contains("disable user") || message.contains("deactivate user")) {
            logger.debug("[AiService] Detected: DISABLE_USER");
            return "DISABLE_USER";
        } else if (message.contains("assign role") || message.contains("update role")) {
            logger.debug("[AiService] Detected: ASSIGN_ROLE");
            return "ASSIGN_ROLE";
        } else if (message.contains("get users") || message.contains("list users")) {
            logger.debug("[AiService] Detected: GET_USERS");
            return "GET_USERS";
        } else if (message.contains("audit") || message.contains("logs")) {
            logger.debug("[AiService] Detected: GET_AUDIT_LOGS");
            return "GET_AUDIT_LOGS";
        } else if (message.contains("add agent") || message.contains("create agent") || message.contains("add user")) {
            logger.debug("[AiService] Detected: ADD_AGENT");
            return "ADD_AGENT";
        } else if (message.contains("delete agent") || message.contains("remove agent") || message.contains("delete user")) {
            logger.debug("[AiService] Detected: DELETE_AGENT");
            return "DELETE_AGENT";
        }
        
        logger.debug("[AiService] No action detected");
        return null;
    }

    private void validateVertexConfiguration() {
        if (gcpProject == null || gcpProject.isBlank()) {
            throw new IllegalStateException("gcp.project is not configured");
        }
        if (gcpRegion == null || gcpRegion.isBlank()) {
            throw new IllegalStateException("gcp.region is not configured");
        }
        if (geminiModel == null || geminiModel.isBlank()) {
            throw new IllegalStateException("gcp.vertex.model is not configured");
        }
        logger.info("[AiService] Vertex AI configuration valid: project={}, region={}, model={}",
            gcpProject, gcpRegion, geminiModel);
    }

    private String extractGeminiText(String responseBody) throws Exception {
        JsonNode root = objectMapper.readTree(responseBody);
        JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
        if (textNode.isMissingNode() || textNode.asText().isBlank()) {
            logger.error("[AiService] Gemini response did not contain candidates[0].content.parts[0].text: {}", responseBody);
            throw new IllegalStateException("Gemini response did not contain generated text");
        }
        return textNode.asText();
    }

    private String localGeminiFallback(String message) {
        String safeMessage = message != null ? message : "";
        String lower = safeMessage.toLowerCase();
        if (lower.contains("role") || lower.contains("assign")) {
            return "I can assign roles to users. Please specify the user ID and desired role.";
        } else if (lower.contains("audit") || lower.contains("log")) {
            return "I'll retrieve the recent audit logs for you.";
        } else if (lower.contains("get users") || lower.contains("list users")) {
            return "I'll retrieve the user list for you.";
        } else if (lower.contains("disable") || lower.contains("deactivate")) {
            return "I can help you manage users. Which user would you like to disable?";
        } else {
            return "I understand you want to: " + safeMessage.substring(0, Math.min(50, safeMessage.length()))
                + "... Please provide more details about what action you'd like to take.";
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toResultMap(Object result) {
        if (result instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return Map.of("success", true, "result", result);
    }

    private String safeMessage(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    private String getCanonicalUser() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() != null) {
                return auth.getPrincipal().toString();
            }
        } catch (Exception e) {
            logger.warn("[AiService] Could not get user from security context", e);
        }
        return "system";
    }

    private String extractUserRole() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getAuthorities() != null) {
                return auth.getAuthorities().stream()
                        .findFirst()
                        .map(Object::toString)
                        .orElse("USER");
            }
        } catch (Exception e) {
            logger.warn("[AiService] Could not extract user role", e);
        }
        return "USER";
    }
}
