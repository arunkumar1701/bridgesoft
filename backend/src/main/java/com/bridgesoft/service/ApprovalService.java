package com.bridgesoft.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ApprovalService {
    private static final Logger logger = LoggerFactory.getLogger(ApprovalService.class);
    
    private final Map<String, ApprovalRequest> pendingApprovals = new ConcurrentHashMap<>();

    public String createApprovalRequest(String action, Map<String, Object> details) {
        String approvalId = UUID.randomUUID().toString();
        ApprovalRequest request = new ApprovalRequest(approvalId, action, details);
        pendingApprovals.put(approvalId, request);
        
        logger.info("[ApprovalService] Created approval request: id={}, action={}, detailKeys={}, pendingCount={}",
            approvalId, action, details != null ? details.keySet() : "[]", pendingApprovals.size());
        return approvalId;
    }

    public boolean approveAction(String approvalId, boolean approved) {
        logger.info("[ApprovalService] Processing approval: id={}, approved={}", approvalId, approved);
        
        ApprovalRequest request = pendingApprovals.get(approvalId);
        if (request == null) {
            logger.warn("[ApprovalService] Approval request not found: id={}", approvalId);
            return false;
        }

        request.setApproved(approved);
        logger.info("[ApprovalService] Approval workflow result: id={}, action={}, approved={}, createdAt={}",
            approvalId, request.getAction(), approved, request.getCreatedAt());
        return approved;
    }

    public ApprovalRequest getApprovalRequest(String approvalId) {
        ApprovalRequest request = pendingApprovals.get(approvalId);
        logger.debug("[ApprovalService] Lookup approval: id={}, found={}", approvalId, request != null);
        return request;
    }

    public static class ApprovalRequest {
        private String id;
        private String action;
        private Map<String, Object> details;
        private boolean approved;
        private long createdAt;

        public ApprovalRequest(String id, String action, Map<String, Object> details) {
            this.id = id;
            this.action = action;
            this.details = details;
            this.createdAt = System.currentTimeMillis();
        }

        public String getId() {
            return id;
        }

        public String getAction() {
            return action;
        }

        public Map<String, Object> getDetails() {
            return details;
        }

        public boolean isApproved() {
            return approved;
        }

        public void setApproved(boolean approved) {
            this.approved = approved;
        }

        public long getCreatedAt() {
            return createdAt;
        }
    }
}
