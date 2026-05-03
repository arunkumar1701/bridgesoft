package com.bridgesoft.service;

import com.bridgesoft.dto.UserStatsDTO;
import com.bridgesoft.entity.User;
import com.bridgesoft.repository.UserRepository;
import com.bridgesoft.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public DashboardService(UserRepository userRepository, AuditLogRepository auditLogRepository) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public UserStatsDTO getStats() {
        long total = userRepository.count();
        long active = userRepository.countByIsActive(true); // Simplified "active"
        
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        
        long new7 = userRepository.countByCreatedAtAfter(sevenDaysAgo);
        long new30 = userRepository.countByCreatedAtAfter(thirtyDaysAgo);
        
        Map<String, Long> roleDist = new HashMap<>();
        userRepository.countUsersByRole().forEach(row -> {
            roleDist.put((String) row[0], (Long) row[1]);
        });
            
        Map<String, Long> realApiUsage = new HashMap<>();
        realApiUsage.put("Auth", auditLogRepository.countByResourceType("SESSION"));
        realApiUsage.put("UserManagement", auditLogRepository.countByResourceType("USER"));
        realApiUsage.put("SystemEvents", auditLogRepository.countByResourceType("SYSTEM"));
        
        long totalReq = realApiUsage.values().stream().reduce(0L, Long::sum);
        String health = totalReq > 5000 ? "Strained" : (totalReq > 1000 ? "Active" : "Optimal");
        
        return new UserStatsDTO(total, active, new7, new30, roleDist, health, realApiUsage);
    }
}
