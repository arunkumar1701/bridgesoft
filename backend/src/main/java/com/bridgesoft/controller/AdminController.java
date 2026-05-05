package com.bridgesoft.controller;

import com.bridgesoft.dto.UserDTO;
import com.bridgesoft.dto.UserStatsDTO;
import com.bridgesoft.entity.Role;
import com.bridgesoft.entity.User;
import com.bridgesoft.repository.RoleRepository;
import com.bridgesoft.repository.UserRepository;
import com.bridgesoft.service.AuditLogService;
import com.bridgesoft.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'MODERATOR')")
public class AdminController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DashboardService dashboardService;
    private final com.bridgesoft.repository.AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    public AdminController(UserRepository userRepository, 
                           RoleRepository roleRepository,
                           DashboardService dashboardService, 
                           com.bridgesoft.repository.AuditLogRepository auditLogRepository,
                           AuditLogService auditLogService,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.dashboardService = dashboardService;
        this.auditLogRepository = auditLogRepository;
        this.auditLogService = auditLogService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(required = false) String query) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size, org.springframework.data.domain.Sort.by("createdAt").descending());
        
        org.springframework.data.domain.Page<User> userPageData;
        if (query != null && !query.trim().isEmpty()) {
            userPageData = userRepository.searchUsers(query, pageable);
        } else {
            userPageData = userRepository.findAllWithRole(pageable);
        }

        org.springframework.data.domain.Page<UserDTO> userPage = userPageData.map(u -> new UserDTO(u.getId(), u.getEmail(),
                        u.getRole() != null ? u.getRole().getName() : "N/A",
                        u.getPhoneNumber(), u.isActive(), u.isEmailVerified(),
                        u.getCreatedAt(), u.getLastLogin()));

        return ResponseEntity.ok(java.util.Map.of(
            "content", userPage.getContent(),
            "totalPages", userPage.getTotalPages(),
            "totalElements", userPage.getTotalElements(),
            "size", userPage.getSize(),
            "number", userPage.getNumber()
        ));
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> createUser(@RequestBody UserDTO userDto) {
        Role role = roleRepository.findByName(userDto.getRole()).orElseThrow();
        User user = new User(userDto.getEmail(), passwordEncoder.encode("Password@123"), role);
        user.setPhoneNumber(userDto.getPhoneNumber());
        user.setActive(true);
        User saved = userRepository.save(user);
        
        logAction("CREATE_USER", saved.getEmail(), "Created new user with email: " + saved.getEmail());
        
        return ResponseEntity.ok(new UserDTO(saved.getId(), saved.getEmail(), saved.getRole().getName(),
                saved.getPhoneNumber(), saved.isActive(), saved.isEmailVerified(), 
                saved.getCreatedAt(), saved.getLastLogin()));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> updateUser(@PathVariable UUID id, @RequestBody UserDTO userDto) {
        User user = userRepository.findById(id).orElseThrow();
        Role role = roleRepository.findByName(userDto.getRole()).orElseThrow();
        
        user.setEmail(userDto.getEmail());
        user.setRole(role);
        user.setPhoneNumber(userDto.getPhoneNumber());
        user.setActive(userDto.isActive());
        
        User saved = userRepository.save(user);
        logAction("UPDATE_USER", saved.getEmail(), "Updated user details for: " + saved.getEmail());
        
        return ResponseEntity.ok(new UserDTO(saved.getId(), saved.getEmail(), saved.getRole().getName(),
                saved.getPhoneNumber(), saved.isActive(), saved.isEmailVerified(), 
                saved.getCreatedAt(), saved.getLastLogin()));
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        User user = userRepository.findById(id).orElseThrow();
        userRepository.delete(user);
        logAction("DELETE_USER", user.getEmail(), "Deleted user: " + user.getEmail());
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/users/{id}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> toggleStatus(@PathVariable UUID id) {
        User user = userRepository.findById(id).orElseThrow();
        user.setActive(!user.isActive());
        User saved = userRepository.save(user);
        
        logAction("TOGGLE_STATUS", saved.getEmail(), "Changed status to: " + (saved.isActive() ? "ACTIVE" : "INACTIVE"));
        
        return ResponseEntity.ok(new UserDTO(saved.getId(), saved.getEmail(), saved.getRole().getName(),
                saved.getPhoneNumber(), saved.isActive(), saved.isEmailVerified(), 
                saved.getCreatedAt(), saved.getLastLogin()));
    }

    @GetMapping("/stats")
    public ResponseEntity<UserStatsDTO> getStats() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/database/{table}")
    public ResponseEntity<?> getDatabaseTable(
            @PathVariable String table,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);

        if ("users".equalsIgnoreCase(table)) {
            org.springframework.data.domain.Page<UserDTO> userPage = userRepository.findAll(pageable)
                    .map(u -> new UserDTO(u.getId(), u.getEmail(), 
                            u.getRole() != null ? u.getRole().getName() : "N/A", 
                            u.getPhoneNumber(), u.isActive(), u.isEmailVerified(), 
                            u.getCreatedAt(), u.getLastLogin()));
            return ResponseEntity.ok(java.util.Map.of(
                "content", userPage.getContent(),
                "totalPages", userPage.getTotalPages(),
                "totalElements", userPage.getTotalElements()
            ));
        }
        if ("roles".equalsIgnoreCase(table)) {
            org.springframework.data.domain.Page<Role> rolePage = roleRepository.findAll(pageable);
            return ResponseEntity.ok(java.util.Map.of(
                "content", rolePage.getContent(),
                "totalPages", rolePage.getTotalPages(),
                "totalElements", rolePage.getTotalElements()
            ));
        }
        if ("audit_logs".equalsIgnoreCase(table)) {
            org.springframework.data.domain.Page<com.bridgesoft.entity.AuditLog> auditPage = auditLogRepository.findAll(pageable);
            return ResponseEntity.ok(java.util.Map.of(
                "content", auditPage.getContent(),
                "totalPages", auditPage.getTotalPages(),
                "totalElements", auditPage.getTotalElements()
            ));
        }
        return ResponseEntity.badRequest().body(java.util.Map.of("error", "Table access unauthorized or invalid"));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<?> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        org.springframework.data.domain.Pageable pageable =
            org.springframework.data.domain.PageRequest.of(page, size,
                org.springframework.data.domain.Sort.by("createdAt").descending());

        List<java.util.Map<String, Object>> result = auditLogRepository.findAll(pageable)
            .stream()
            .map(log -> {
                java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("id",           log.getId());
                m.put("action",       log.getAction());
                m.put("resourceType", log.getResourceType());
                m.put("status",       log.getStatus());
                m.put("ipAddress",    log.getIpAddress());
                m.put("createdAt",    log.getCreatedAt() != null ? log.getCreatedAt().toString() : null);
                // Include user email safely (avoid lazy-load)
                m.put("userEmail",    (log.getUser() != null) ? log.getUser().getEmail() : "system");
                return m;
            })
            .collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    private void logAction(String action, String target, String details) {
        User admin = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        auditLogService.logAction(admin, action, target, details);
    }
}
