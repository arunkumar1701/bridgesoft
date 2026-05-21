package com.bridgesoft.dto;

import java.util.Map;

public class AiChatRequest {
    private String message;
    private String role;
    private Map<String, Object> context;

    public AiChatRequest() {}

    public AiChatRequest(String message, String role) {
        this.message = message;
        this.role = role;
        this.context = Map.of();
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Map<String, Object> getContext() {
        return context;
    }

    public void setContext(Map<String, Object> context) {
        this.context = context;
    }
}
