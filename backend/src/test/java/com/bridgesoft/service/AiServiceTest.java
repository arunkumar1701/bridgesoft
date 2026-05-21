package com.bridgesoft.service;

import com.bridgesoft.dto.AiChatRequest;
import com.bridgesoft.dto.AiChatResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiServiceTest {

    private PolicyEngine policyEngine;
    private AiToolRegistry toolRegistry;
    private ApprovalService approvalService;
    private ObjectMapper objectMapper;
    private AiService aiService;

    @BeforeEach
    void setUp() {
        policyEngine = mock(PolicyEngine.class);
        toolRegistry = mock(AiToolRegistry.class);
        approvalService = mock(ApprovalService.class);
        objectMapper = new ObjectMapper();

        aiService = new AiService(policyEngine, toolRegistry, approvalService, objectMapper);
    }

    @Test
    void testProcessMessage_PolicyDenied() {
        AiChatRequest request = new AiChatRequest();
        request.setMessage("delete agent 123");
        request.setRole("USER");

        PolicyEngine.PolicyEvaluationResult deniedResult = new PolicyEngine.PolicyEvaluationResult();
        deniedResult.setAllowed(false);
        deniedResult.setRiskLevel("HIGH");
        deniedResult.setReason("Only ADMIN can perform agent or user management actions");

        when(policyEngine.evaluate(anyString(), anyString(), any())).thenReturn(deniedResult);

        AiChatResponse response = aiService.processMessage(request);

        assertNotNull(response);
        assertEquals("DENIED", response.getStatus());
        assertEquals("HIGH", response.getRiskLevel());
        assertEquals("DELETE_AGENT", response.getSuggestedAction());
        assertTrue(response.getResponse().contains("Action not allowed"));
    }

    @Test
    void testProcessMessage_ChatFallback() {
        AiChatRequest request = new AiChatRequest();
        request.setMessage("Hello there");
        request.setRole("USER");

        PolicyEngine.PolicyEvaluationResult allowedResult = new PolicyEngine.PolicyEvaluationResult();
        allowedResult.setAllowed(true);
        allowedResult.setRiskLevel("LOW");
        allowedResult.setReason("No governed action detected");

        when(policyEngine.evaluate(anyString(), any(), any())).thenReturn(allowedResult);

        AiChatResponse response = aiService.processMessage(request);

        assertNotNull(response);
        assertEquals("COMPLETED", response.getStatus());
        assertEquals("LOW", response.getRiskLevel());
        assertNull(response.getSuggestedAction());
        // Since API key is blank/null and Vertex is disabled, it should use localGeminiFallback
        assertTrue(response.getResponse().contains("I understand you want to: Hello there"));
    }
}
