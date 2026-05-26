package com.bridgesoft.controller;

import com.bridgesoft.dto.AiChatRequest;
import com.bridgesoft.dto.AiChatResponse;
import com.bridgesoft.service.AiService;
import com.bridgesoft.service.ApprovalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * AI Chat Controller
 * Provides endpoints for AI-powered governance requests
 */
@RestController
@RequestMapping("/api/ai/chat")
public class AiChatController {
    private static final Logger logger = LoggerFactory.getLogger(AiChatController.class);

    private final AiService aiService;
    private final ApprovalService approvalService;

    public AiChatController(AiService aiService, ApprovalService approvalService) {
        this.aiService = aiService;
        this.approvalService = approvalService;
        logger.info("[AiChatController] Initialized");
    }

    /**
     * POST /api/ai/chat
     * Process an AI chat message
     */
    @PostMapping
    public ResponseEntity<AiChatResponse> chat(@RequestBody AiChatRequest request) {
        try {
            logger.info("[AiChatController] Incoming chat request: messageLength={}, role={}, contextKeys={}",
                request != null && request.getMessage() != null ? request.getMessage().length() : 0,
                request != null ? request.getRole() : null,
                request != null && request.getContext() != null ? request.getContext().keySet() : "[]");

            if (request == null) {
                logger.warn("[AiChatController] Null request body received");
                AiChatResponse response = new AiChatResponse("Request body is required.");
                response.setStatus("ERROR");
                response.setErrorCode("INVALID_REQUEST");
                return ResponseEntity.badRequest().body(response);
            }

            if (request.getMessage() == null || request.getMessage().isBlank()) {
                logger.warn("[AiChatController] Empty message received");
                AiChatResponse response = new AiChatResponse("Message cannot be empty.");
                response.setStatus("ERROR");
                response.setErrorCode("INVALID_REQUEST");
                return ResponseEntity.badRequest().body(response);
            }

            AiChatResponse response = aiService.processMessage(request);
            logger.info("[AiChatController] Final execution status: status={}, action={}, risk={}, errorCode={}",
                response.getStatus(), response.getSuggestedAction(), response.getRiskLevel(), response.getErrorCode());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("[AiChatController] UNHANDLED ERROR", e);
            AiChatResponse errorResponse = new AiChatResponse("AI governance request failed: " + safeMessage(e));
            errorResponse.setStatus("ERROR");
            errorResponse.setRiskLevel("HIGH");
            errorResponse.setErrorCode("AI_CHAT_UNHANDLED_ERROR");
            errorResponse.setErrorDetails(Map.of(
                "exception", e.getClass().getName(),
                "message", safeMessage(e)
            ));
            return ResponseEntity.ok(errorResponse);
        }
    }

    /**
     * GET /api/ai/chat/commands
     * Get available commands based on user role
     */
    @GetMapping("/commands")
    public ResponseEntity<Map<String, Object>> getAvailableCommands() {
        try {
            logger.info("[AiChatController] Fetching available commands for current user");
            Map<String, Object> commands = aiService.getAvailableCommands();
            logger.info("[AiChatController] Returning {} command categories", 
                commands != null ? commands.size() : 0);
            return ResponseEntity.ok(commands);
        } catch (Exception e) {
            logger.error("[AiChatController] ERROR fetching commands", e);
            return ResponseEntity.ok(Map.of(
                "error", "Failed to fetch commands: " + safeMessage(e),
                "commands", Map.of()
            ));
        }
    }

    /**
     * POST /api/ai/chat/approvals/{approvalId}/process
     * Process an approval request
     */
    @PostMapping("/approvals/{approvalId}/process")
    public ResponseEntity<Map<String, Object>> processApproval(
            @PathVariable String approvalId,
            @RequestBody Map<String, Boolean> body) {
        
        logger.info("[AiChatController] Processing approval: id={}", approvalId);
        
        try {
            Boolean approved = body.getOrDefault("approved", false);
            boolean result = approvalService.approveAction(approvalId, approved);
            
            logger.info("[AiChatController] Approval processed: id={}, result={}", approvalId, result);
            return ResponseEntity.ok(Map.of(
                "result", result ? "approved" : "rejected",
                "message", result ? "Action approved and executed" : "Action rejected"
            ));

        } catch (Exception e) {
            logger.error("[AiChatController] ERROR processing approval", e);
            return ResponseEntity.status(500).body(Map.of(
                "error", e.getMessage()
            ));
        }
    }

    private String safeMessage(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    /**
     * Health check endpoint for AI service
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        logger.debug("[AiChatController] Health check requested");
        return ResponseEntity.ok(Map.of(
            "status", "ok",
            "service", "ai-chat"
        ));
    }
}
