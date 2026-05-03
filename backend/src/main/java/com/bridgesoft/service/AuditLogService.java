package com.bridgesoft.service;

import com.bridgesoft.entity.AuditLog;
import com.bridgesoft.entity.User;
import com.bridgesoft.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void logAction(User admin, String action, String target, String details) {
        AuditLog log = new AuditLog();
        log.setUser(admin);
        log.setAction(action);
        log.setResourceType(target);
        log.setStatus("SUCCESS");
        log.setIpAddress("INTERNAL");
        java.util.Map<String, Object> detailsMap = new java.util.HashMap<>();
        detailsMap.put("info", details);
        log.setDetails(detailsMap);
        auditLogRepository.save(log);
    }
}
