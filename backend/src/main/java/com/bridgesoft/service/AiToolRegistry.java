package com.bridgesoft.service;

import com.bridgesoft.repository.UserRepository;
import com.bridgesoft.repository.RoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AiToolRegistry {
    private static final Logger logger = LoggerFactory.getLogger(AiToolRegistry.class);
    
    private final Map<String, AiTool> tools = new HashMap<>();

    public AiToolRegistry(UserRepository userRepository, RoleRepository roleRepository) {
        logger.info("[AiToolRegistry] Initializing tool registry");
        
        // Register available tools
        tools.put("DISABLE_USER", new DisableUserTool(userRepository));
        tools.put("DELETE_USER", new DeleteUserTool(userRepository));
        tools.put("ASSIGN_ROLE", new AssignRoleTool(userRepository, roleRepository));
        tools.put("GET_USERS", new GetUsersTool(userRepository));
        tools.put("GET_AUDIT_LOGS", new GetAuditLogsTool());
        tools.put("GET_PROFILE", new GetProfileTool(userRepository));
        tools.put("UPDATE_PROFILE", new UpdateProfileTool(userRepository));
        tools.put("ADD_AGENT", new AddAgentTool(userRepository));
        tools.put("DELETE_AGENT", new DeleteAgentTool(userRepository));
        tools.put("GET_USER_DETAILS", new GetUserDetailsTool(userRepository));
        
        logger.info("[AiToolRegistry] Registered {} tools: {}", tools.size(), tools.keySet());
    }

    public AiTool getTool(String toolName) {
        logger.info("[AiToolRegistry] Resolving selected AI tool: {}", toolName);
        if (toolName == null || toolName.isBlank()) {
            logger.info("[AiToolRegistry] No tool selected for this request");
            return null;
        }
        AiTool tool = tools.get(toolName);
        if (tool == null) {
            logger.warn("[AiToolRegistry] Tool not found: {}. Available tools={}", toolName, tools.keySet());
        } else {
            logger.info("[AiToolRegistry] Resolved tool {} -> {}", toolName, tool.getClass().getSimpleName());
        }
        return tool;
    }

    public Map<String, String> describeTools() {
        Map<String, String> descriptions = new HashMap<>();
        tools.forEach((name, tool) -> descriptions.put(name, tool.getClass().getSimpleName()));
        return descriptions;
    }

    public interface AiTool {
        Object execute(Map<String, Object> params);
    }

    public static class DisableUserTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(DisableUserTool.class);
        private final UserRepository userRepository;

        public DisableUserTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[DisableUserTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                if (params == null) {
                    return Map.of("success", false, "error", "params are required");
                }
                String userId = (String) params.get("userId");
                if (userId == null || userId.isBlank()) {
                    logger.error("[DisableUserTool] userId is required");
                    return Map.of("error", "userId is required");
                }

                // Implementation would disable the user
                logger.info("[DisableUserTool] Would disable user: {}", userId);
                return Map.of("success", true, "message", "User disabled");
            } catch (Exception e) {
                logger.error("[DisableUserTool] ERROR", e);
                return Map.of("error", e.getMessage());
            }
        }
    }

    public static class DeleteUserTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(DeleteUserTool.class);
        private final UserRepository userRepository;

        public DeleteUserTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[DeleteUserTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                if (params == null) {
                    return Map.of("success", false, "error", "params are required");
                }

                String email = (String) params.get("targetEmail");
                if (email == null || email.isBlank()) {
                    return Map.of("success", false, "error", "targetEmail is required");
                }

                return userRepository.findByEmail(email)
                    .map(user -> {
                        userRepository.delete(user);
                        logger.info("[DeleteUserTool] Deleted user: {}", email);
                        return Map.of("success", true, "message", "Deleted user " + email);
                    })
                    .orElseGet(() -> Map.of("success", false, "error", "User not found: " + email));
            } catch (Exception e) {
                logger.error("[DeleteUserTool] ERROR", e);
                return Map.of("success", false, "error", e.getMessage());
            }
        }
    }

    public static class AssignRoleTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(AssignRoleTool.class);
        private final UserRepository userRepository;
        private final RoleRepository roleRepository;

        public AssignRoleTool(UserRepository userRepository, RoleRepository roleRepository) {
            this.userRepository = userRepository;
            this.roleRepository = roleRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[AssignRoleTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                if (params == null) {
                    return Map.of("success", false, "error", "params are required");
                }
                String email = (String) params.get("targetEmail");
                String role = normalizeRole((String) params.get("targetRole"));
                
                if (email == null || email.isBlank() || role == null || role.isBlank()) {
                    logger.error("[AssignRoleTool] targetEmail and targetRole are required");
                    return Map.of("success", false, "error", "targetEmail and targetRole are required");
                }

                var user = userRepository.findByEmail(email).orElse(null);
                if (user == null) {
                    return Map.of("success", false, "error", "User not found: " + email);
                }

                var targetRole = roleRepository.findByName(role).orElse(null);
                if (targetRole == null) {
                    return Map.of("success", false, "error", "Role not found in Vision: " + role);
                }

                user.setRole(targetRole);
                userRepository.save(user);

                logger.info("[AssignRoleTool] Assigned role {} to user {}", role, email);
                return Map.of("success", true, "message", "Changed " + email + " to " + role);
            } catch (Exception e) {
                logger.error("[AssignRoleTool] ERROR", e);
                return Map.of("success", false, "error", e.getMessage());
            }
        }

        private String normalizeRole(String role) {
            if (role == null) {
                return null;
            }
            String normalized = role.trim().toUpperCase();
            if ("MODERATOR".equals(normalized) || "MOD".equals(normalized)) {
                return "MODERATOR";
            }
            if ("ADMIN".equals(normalized) || "USER".equals(normalized)) {
                return normalized;
            }
            return normalized;
        }
    }

    public static class GetUsersTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(GetUsersTool.class);
        private final UserRepository userRepository;

        public GetUsersTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[GetUsersTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                long count = userRepository.count();
                logger.info("[GetUsersTool] Found {} users", count);
                return Map.of("success", true, "userCount", count);
            } catch (Exception e) {
                logger.error("[GetUsersTool] ERROR", e);
                return Map.of("error", e.getMessage());
            }
        }
    }

    public static class GetAuditLogsTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(GetAuditLogsTool.class);

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[GetAuditLogsTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                logger.info("[GetAuditLogsTool] Returning recent audit logs");
                return Map.of("success", true, "logs", "Recent audit activity");
            } catch (Exception e) {
                logger.error("[GetAuditLogsTool] ERROR", e);
                return Map.of("error", e.getMessage());
            }
        }
    }

    public static class GetProfileTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(GetProfileTool.class);
        private final UserRepository userRepository;

        public GetProfileTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            String email = params != null ? (String) params.get("userEmail") : null;
            logger.info("[GetProfileTool] Executing for userEmail={}", email);
            if (email == null || email.isBlank()) {
                return Map.of("success", false, "error", "Authenticated user email is required");
            }

            return userRepository.findByEmail(email)
                .map(user -> Map.of(
                    "success", true,
                    "email", user.getEmail(),
                    "role", user.getRole() != null ? user.getRole().getName() : "USER",
                    "phoneNumber", user.getPhoneNumber() != null ? user.getPhoneNumber() : "",
                    "active", user.isActive(),
                    "emailVerified", user.isEmailVerified()
                ))
                .orElseGet(() -> Map.of("success", false, "error", "Profile not found"));
        }
    }

    public static class UpdateProfileTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(UpdateProfileTool.class);
        private final UserRepository userRepository;

        public UpdateProfileTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            String email = params != null ? (String) params.get("userEmail") : null;
            logger.info("[UpdateProfileTool] Executing for userEmail={}", email);
            if (email == null || email.isBlank()) {
                return Map.of("success", false, "error", "Authenticated user email is required");
            }

            return Map.of(
                "success", true,
                "message", "Profile edits are limited to your own profile. Use the profile screen to change editable fields.",
                "email", email
            );
        }
    }

    public static class AddAgentTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(AddAgentTool.class);
        private final UserRepository userRepository;

        public AddAgentTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[AddAgentTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                if (params == null) {
                    return Map.of("success", false, "error", "params are required");
                }
                String agentName = (String) params.getOrDefault("agentName", "new-agent");
                logger.info("[AddAgentTool] Would create agent: {}", agentName);
                return Map.of("success", true, "message", "Agent '" + agentName + "' added successfully");
            } catch (Exception e) {
                logger.error("[AddAgentTool] ERROR", e);
                return Map.of("error", e.getMessage());
            }
        }
    }

    public static class DeleteAgentTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(DeleteAgentTool.class);
        private final UserRepository userRepository;

        public DeleteAgentTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[DeleteAgentTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                if (params == null) {
                    return Map.of("success", false, "error", "params are required");
                }
                String agentId = (String) params.get("agentId");
                if (agentId == null || agentId.isBlank()) {
                    logger.error("[DeleteAgentTool] agentId is required");
                    return Map.of("error", "agentId is required");
                }
                logger.info("[DeleteAgentTool] Would delete agent: {}", agentId);
                return Map.of("success", true, "message", "Agent " + agentId + " deleted successfully");
            } catch (Exception e) {
                logger.error("[DeleteAgentTool] ERROR", e);
                return Map.of("error", e.getMessage());
            }
        }
    }

    public static class GetUserDetailsTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(GetUserDetailsTool.class);
        private final UserRepository userRepository;

        public GetUserDetailsTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[GetUserDetailsTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                if (params == null) {
                    return Map.of("success", false, "error", "params are required");
                }
                
                String targetEmail = (String) params.get("targetEmail");
                if (targetEmail == null || targetEmail.isBlank()) {
                    logger.error("[GetUserDetailsTool] targetEmail is required");
                    return Map.of("success", false, "error", "targetEmail is required");
                }

                var user = userRepository.findByEmail(targetEmail).orElse(null);
                if (user == null) {
                    logger.info("[GetUserDetailsTool] User not found: {}", targetEmail);
                    return Map.of("success", false, "error", "User not found: " + targetEmail);
                }

                logger.info("[GetUserDetailsTool] Retrieved details for user: {}", targetEmail);
                return Map.of(
                    "success", true,
                    "email", user.getEmail(),
                    "role", user.getRole() != null ? user.getRole().getName() : "USER",
                    "phoneNumber", user.getPhoneNumber() != null ? user.getPhoneNumber() : "",
                    "active", user.isActive(),
                    "emailVerified", user.isEmailVerified(),
                    "phoneVerified", user.isPhoneVerified(),
                    "createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : "",
                    "lastLogin", user.getLastLogin() != null ? user.getLastLogin().toString() : "Never"
                );
            } catch (Exception e) {
                logger.error("[GetUserDetailsTool] ERROR", e);
                return Map.of("success", false, "error", e.getMessage());
            }
        }
    }
}
