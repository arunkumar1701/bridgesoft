package com.bridgesoft.dto;

import java.util.Map;

public class AiChatResponse {
    private String response;
    private String suggestedAction;
    private String status;
    private Map<String, Object> executionResult;
    private String approvalId;
    private String riskLevel;
    private String reasoning;
    private Double confidence;
    private String errorCode;
    private Map<String, Object> errorDetails;

    public AiChatResponse() {}

    public AiChatResponse(String response) {
        this.response = response;
        this.confidence = 0.85;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public String getSuggestedAction() {
        return suggestedAction;
    }

    public void setSuggestedAction(String suggestedAction) {
        this.suggestedAction = suggestedAction;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Map<String, Object> getExecutionResult() {
        return executionResult;
    }

    public void setExecutionResult(Map<String, Object> executionResult) {
        this.executionResult = executionResult;
    }

    public String getApprovalId() {
        return approvalId;
    }

    public void setApprovalId(String approvalId) {
        this.approvalId = approvalId;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getReasoning() {
        return reasoning;
    }

    public void setReasoning(String reasoning) {
        this.reasoning = reasoning;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public Map<String, Object> getErrorDetails() {
        return errorDetails;
    }

    public void setErrorDetails(Map<String, Object> errorDetails) {
        this.errorDetails = errorDetails;
    }
}
