package com.bridgesoft.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PolicyEngineTest {

    private PolicyEngine policyEngine;

    @BeforeEach
    void setUp() {
        policyEngine = new PolicyEngine();
    }

    @Test
    void testEvaluate_NoAction() {
        PolicyEngine.PolicyEvaluationResult result = policyEngine.evaluate("test-user", null, null);
        assertTrue(result.isAllowed());
        assertEquals("LOW", result.getRiskLevel());
        assertFalse(result.isRequiresApproval());
        assertTrue(result.getReason().contains("No governed action detected"));
    }

    @Test
    void testEvaluate_AdminCanAddAgent() {
        Map<String, Object> context = new HashMap<>();
        context.put("userRole", "ADMIN");

        PolicyEngine.PolicyEvaluationResult result = policyEngine.evaluate("admin-user", "ADD_AGENT", context);
        assertTrue(result.isAllowed());
        assertEquals("MEDIUM", result.getRiskLevel());
        assertTrue(result.isRequiresApproval());
        assertEquals("Policy evaluation passed", result.getReason());
    }

    @Test
    void testEvaluate_UserCannotAddAgent() {
        Map<String, Object> context = new HashMap<>();
        context.put("userRole", "USER");

        PolicyEngine.PolicyEvaluationResult result = policyEngine.evaluate("normal-user", "ADD_AGENT", context);
        assertFalse(result.isAllowed());
        assertEquals("HIGH", result.getRiskLevel());
        assertFalse(result.isRequiresApproval());
        assertEquals("Only ADMIN can perform agent or user management actions", result.getReason());
    }

    @Test
    void testEvaluate_AdminCanDeleteAgent() {
        Map<String, Object> context = new HashMap<>();
        context.put("userRole", "ROLE_ADMIN");

        PolicyEngine.PolicyEvaluationResult result = policyEngine.evaluate("admin-user", "DELETE_AGENT", context);
        assertTrue(result.isAllowed());
        assertEquals("MEDIUM", result.getRiskLevel());
        assertTrue(result.isRequiresApproval());
        assertEquals("Policy evaluation passed", result.getReason());
    }

    @Test
    void testEvaluate_UserCannotDeleteAgent() {
        Map<String, Object> context = new HashMap<>();
        context.put("userRole", "USER");

        PolicyEngine.PolicyEvaluationResult result = policyEngine.evaluate("normal-user", "DELETE_AGENT", context);
        assertFalse(result.isAllowed());
        assertEquals("HIGH", result.getRiskLevel());
        assertFalse(result.isRequiresApproval());
        assertEquals("Only ADMIN can perform agent or user management actions", result.getReason());
    }
}
