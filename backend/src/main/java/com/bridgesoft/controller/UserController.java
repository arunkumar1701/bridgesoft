package com.bridgesoft.controller;

import com.bridgesoft.entity.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final com.bridgesoft.repository.UserRepository userRepository;
    private final com.bridgesoft.repository.AuditLogRepository auditLogRepository;
    private final com.bridgesoft.service.DashboardService dashboardService;

    public UserController(com.bridgesoft.repository.UserRepository userRepository, 
                          com.bridgesoft.repository.AuditLogRepository auditLogRepository,
                          com.bridgesoft.service.DashboardService dashboardService) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/vault")
    public ResponseEntity<Map<String, Object>> getVaultData() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        if ("ADMIN".equals(user.getRole().getName())) {
            long totalUsers = userRepository.count();
            long totalLogs = auditLogRepository.count();
            String javaVersion = System.getProperty("java.version");
            String osName = System.getProperty("os.name");
            
            return ResponseEntity.ok(Map.of(
                "level", "TOP_SECRET",
                "message", "Vision Administrative DataVault. Access restricted to L3+ clearance holders.",
                "data", List.of(
                    Map.of("id", "PROD-DB-STAT", "name", "Core Database Infrastructure", "value", "PostgreSQL 16.2 | Total Managed Entities: " + (totalUsers + totalLogs)),
                    Map.of("id", "SEC-ALGO-PROD", "name", "JWT Signing Algorithm", "value", "HS512 (SHA-512 cryptographic hash)"),
                    Map.of("id", "SRV-INFO-NODE", "name", "Active Server Node", "value", "Runtime: Java " + javaVersion + " | OS: " + osName),
                    Map.of("id", "AUDIT-INTEGRITY", "name", "Tamper-Proof Audit Logging", "value", "STATUS: OPTIMAL | Total Logs Sequenced: " + totalLogs)
                )
            ));
        } else {
            String maskedPhone = "HIDDEN";
            if (user.getPhoneNumber() != null && user.getPhoneNumber().length() > 4) {
                maskedPhone = user.getPhoneNumber().substring(0, 3) + "****" + user.getPhoneNumber().substring(user.getPhoneNumber().length() - 3);
            }

            return ResponseEntity.ok(Map.of(
                "level", "Standard Clearance",
                "message", "Secure user-space vault. Encrypted session metadata and preferences.",
                "data", List.of(
                    Map.of("id", "USER-SESS-JWT", "name", "Auth Session Mode", "value", "JWT Stateless Token | TTL: 24h"),
                    Map.of("id", "USER-MFA-NODE", "name", "Verified MFA Device", "value", "Primary Phone: " + maskedPhone),
                    Map.of("id", "USER-CRYP-TLS", "name", "Encryption Layer", "value", "TLS 1.3 | AES_256_GCM (End-to-End)")
                )
            ));
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<com.bridgesoft.dto.UserStatsDTO> getUserStats() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        long userCount = 1;
        long active = user.isActive() ? 1 : 0;
        
        java.util.Map<String, Long> roleDist = new java.util.HashMap<>();
        roleDist.put(user.getRole().getName(), 1L);
        
        List<com.bridgesoft.entity.AuditLog> logs = auditLogRepository.findByUser(user);
        long logins = logs.stream().filter(l -> "LOGIN".equals(l.getAction())).count();
        long vaultAccess = logs.stream().filter(l -> "ACCESS_VAULT".equals(l.getAction())).count();
        
        java.util.Map<String, Long> apiUsage = new java.util.HashMap<>();
        apiUsage.put("Logins", logins);
        apiUsage.put("Vault Access", vaultAccess);
        
        return ResponseEntity.ok(new com.bridgesoft.dto.UserStatsDTO(userCount, active, 0, 0, roleDist, "Personal Node Active", apiUsage));
    }

    @GetMapping("/activity")
    public ResponseEntity<List<java.util.Map<String, Object>>> getUserActivity() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<com.bridgesoft.entity.AuditLog> logs = auditLogRepository.findByUser(user);
        
        List<java.util.Map<String, Object>> displayLogs = logs.stream()
            .sorted(java.util.Comparator.comparing(com.bridgesoft.entity.AuditLog::getCreatedAt).reversed())
            .limit(5)
            .map(log -> java.util.Map.<String, Object>of(
                "detail", log.getAction() + " on " + log.getResourceType(),
                "date", log.getCreatedAt(),
                "type", "USER LOG",
                "status", log.getStatus().toUpperCase()
            ))
            .collect(java.util.stream.Collectors.toList());
            
        return ResponseEntity.ok(displayLogs);
    }
}
