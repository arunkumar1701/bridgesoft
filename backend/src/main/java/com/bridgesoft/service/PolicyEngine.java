package com.bridgesoft.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class PolicyEngine {
    private static final Logger logger = LoggerFactory.getLogger(PolicyEngine.class);

    /**
     * Evaluates governance policies for AI requests
     */
    public PolicyEvaluationResult evaluate(String userId, String action, Map<String, Object> context) {
        logger.info("[PolicyEngine] Evaluating policy for userId={}, action={}, contextKeys={}",
            userId, action, context != null ? context.keySet() : "[]");

        PolicyEvaluationResult result = new PolicyEvaluationResult();
        result.setAllowed(true);
        result.setRiskLevel("LOW");
        result.setRequiresApproval(false);

        try {
            // Null safety checks
            if (userId == null || userId.isBlank()) {
                logger.warn("[PolicyEngine] userId is null/blank");
                userId = "unknown";
            }
            if (context == null) {
                logger.warn("[PolicyEngine] context is null, using empty map");
                context = Map.of();
            }
            Map<String, Object> safeContext = new HashMap<>(context);
            Object tenant = safeContext.getOrDefault("tenant", "unknown");
            Object requestUser = safeContext.getOrDefault("user", userId);
            Object resource = safeContext.getOrDefault("resource", "unknown");
            Object deviceContext = safeContext.getOrDefault("deviceContext", Map.of());
            logger.info("[PolicyEngine] Context normalized: tenant={}, user={}, resource={}, deviceContextPresent={}",
                tenant, requestUser, resource, deviceContext != null);

            if (action == null || action.isBlank()) {
                result.setReason("No governed action detected; conversational response allowed");
                logger.info("[PolicyEngine] Result: allowed={}, riskLevel={}, requiresApproval={}, reason={}",
                    result.isAllowed(), result.getRiskLevel(), result.isRequiresApproval(), result.getReason());
                return result;
            }

            String userRole = normalizeRole(String.valueOf(safeContext.getOrDefault("userRole", "USER")));
            logger.info("[PolicyEngine] Checking role-based access for action={}, userRole={}", action, userRole);

            if (isAdminAction(action)) {
                if (!"ADMIN".equals(userRole)) {
                    result.setAllowed(false);
                    result.setReason("Only ADMIN can perform Vision AI user-management, role-management, agent-management, or audit actions");
                    result.setRiskLevel("HIGH");
                    logger.warn("[PolicyEngine] BLOCKED: {} attempted {} without ADMIN role", userId, action);
                    return result;
                }
                result.setRiskLevel("MEDIUM");
                result.setRequiresApproval(isDestructiveAction(action));
            } else if (!isUserAllowedAction(action)) {
                result.setAllowed(false);
                result.setReason("USER can only request information and edit their own profile through Vision AI");
                result.setRiskLevel("HIGH");
                logger.warn("[PolicyEngine] BLOCKED: {} attempted unsupported action {} as role {}", userId, action, userRole);
                return result;
            }

            result.setReason("Policy evaluation passed");
            logger.info("[PolicyEngine] Result: allowed={}, riskLevel={}, requiresApproval={}, reason={}",
                result.isAllowed(), result.getRiskLevel(), result.isRequiresApproval(), result.getReason());
        } catch (Exception e) {
            logger.error("[PolicyEngine] ERROR during policy evaluation", e);
            result.setAllowed(false);
            result.setReason("Policy engine error: " + e.getMessage());
            result.setRiskLevel("HIGH");
        }

        return result;
    }

    private boolean isAdminAction(String action) {
        return "DISABLE_USER".equals(action)
            || "DELETE_USER".equals(action)
            || "ASSIGN_ROLE".equals(action)
            || "ADD_AGENT".equals(action)
            || "DELETE_AGENT".equals(action)
            || "GET_USERS".equals(action)
            || "GET_AUDIT_LOGS".equals(action);
    }

    private boolean isDestructiveAction(String action) {
        return "DISABLE_USER".equals(action)
            || "DELETE_USER".equals(action)
            || "ASSIGN_ROLE".equals(action)
            || "ADD_AGENT".equals(action)
            || "DELETE_AGENT".equals(action);
    }

    private boolean isUserAllowedAction(String action) {
        return "GET_PROFILE".equals(action)
            || "UPDATE_PROFILE".equals(action)
            || "GET_HELP".equals(action);
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "USER";
        }
        return role.replace("ROLE_", "").trim().toUpperCase();
    }

    public static class PolicyEvaluationResult {
        private boolean allowed;
        private String riskLevel;
        private boolean requiresApproval;
        private String reason;

        public boolean isAllowed() {
            return allowed;
        }

        public void setAllowed(boolean allowed) {
            this.allowed = allowed;
        }

        public String getRiskLevel() {
            return riskLevel;
        }

        public void setRiskLevel(String riskLevel) {
            this.riskLevel = riskLevel;
        }

        public boolean isRequiresApproval() {
            return requiresApproval;
        }

        public void setRequiresApproval(boolean requiresApproval) {
            this.requiresApproval = requiresApproval;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
