package com.bridgesoft.service;

import com.bridgesoft.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AiToolRegistry {
    private static final Logger logger = LoggerFactory.getLogger(AiToolRegistry.class);
    
    private final Map<String, AiTool> tools = new HashMap<>();

    public AiToolRegistry(UserRepository userRepository) {
        logger.info("[AiToolRegistry] Initializing tool registry");
        
        // Register available tools
        tools.put("DISABLE_USER", new DisableUserTool(userRepository));
        tools.put("ASSIGN_ROLE", new AssignRoleTool(userRepository));
        tools.put("GET_USERS", new GetUsersTool(userRepository));
        tools.put("GET_AUDIT_LOGS", new GetAuditLogsTool());
        tools.put("ADD_AGENT", new AddAgentTool(userRepository));
        tools.put("DELETE_AGENT", new DeleteAgentTool(userRepository));
        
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

    public static class AssignRoleTool implements AiTool {
        private static final Logger logger = LoggerFactory.getLogger(AssignRoleTool.class);
        private final UserRepository userRepository;

        public AssignRoleTool(UserRepository userRepository) {
            this.userRepository = userRepository;
        }

        @Override
        public Object execute(Map<String, Object> params) {
            logger.info("[AssignRoleTool] Executing with paramKeys={}", params != null ? params.keySet() : "[]");
            try {
                if (params == null) {
                    return Map.of("success", false, "error", "params are required");
                }
                String userId = (String) params.get("userId");
                String role = (String) params.get("role");
                
                if (userId == null || role == null) {
                    logger.error("[AssignRoleTool] userId and role are required");
                    return Map.of("error", "userId and role are required");
                }

                logger.info("[AssignRoleTool] Would assign role {} to user {}", role, userId);
                return Map.of("success", true, "message", "Role assigned");
            } catch (Exception e) {
                logger.error("[AssignRoleTool] ERROR", e);
                return Map.of("error", e.getMessage());
            }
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
}
