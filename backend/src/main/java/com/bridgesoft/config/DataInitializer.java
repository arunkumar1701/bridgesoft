package com.bridgesoft.config;

import com.bridgesoft.entity.Permission;
import com.bridgesoft.entity.Role;
import com.bridgesoft.entity.User;
import com.bridgesoft.repository.PermissionRepository;
import com.bridgesoft.repository.RoleRepository;
import com.bridgesoft.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initData(
            RoleRepository roleRepository, 
            PermissionRepository permissionRepository, 
            UserRepository userRepository, 
            PasswordEncoder passwordEncoder,
            org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        return args -> {
            if (roleRepository.count() == 0) {
                // Create USER Role
                Role userRole = roleRepository.save(new Role("USER", "Standard user with basic permissions"));
                permissionRepository.save(new Permission(userRole, "profile", "READ"));
                permissionRepository.save(new Permission(userRole, "profile", "UPDATE"));

                // Create ADMIN Role
                Role adminRole = roleRepository.save(new Role("ADMIN", "Administrator with full system access"));
                permissionRepository.save(new Permission(adminRole, "users", "CREATE"));
                permissionRepository.save(new Permission(adminRole, "users", "READ"));
                permissionRepository.save(new Permission(adminRole, "users", "UPDATE"));
                permissionRepository.save(new Permission(adminRole, "users", "DELETE"));
                permissionRepository.save(new Permission(adminRole, "audit_logs", "READ"));

                // Create MODERATOR Role
                Role modRole = roleRepository.save(new Role("MODERATOR", "Content moderator with review permissions"));
                permissionRepository.save(new Permission(modRole, "reports", "READ"));
                permissionRepository.save(new Permission(modRole, "reports", "UPDATE"));

                System.out.println("Default roles and permissions seeded.");
            }

            Role adminRole = roleRepository.findByName("ADMIN").orElseThrow();
            Role userRole = roleRepository.findByName("USER").orElseThrow();

            // Default Admin & User
            if (userRepository.findByEmail("admin@example.com").isEmpty()) {
                User admin = new User("admin@example.com", passwordEncoder.encode("password"), adminRole);
                admin.setEmailVerified(true);
                userRepository.save(admin);
            }
            
            if (userRepository.findByEmail("user@example.com").isEmpty()) {
                User user = new User("user@example.com", passwordEncoder.encode("password"), userRole);
                user.setEmailVerified(true);
                userRepository.save(user);
            }

            // Bulk Seed 10k Users
            long currentCount = userRepository.count();
            System.out.println("[SEEDER] Current user count in DB: " + currentCount);
            if (currentCount < 10000) {
                int toAdd = 10000 - (int) currentCount;
                System.out.println("[SEEDER] Seeding " + toAdd + " users into database...");
                
                try {
                    String pass = passwordEncoder.encode("BridgeSoft@2025");
                    UUID rId = userRole.getId();

                    // FIX: Include updated_at which is NOT NULL in schema
                    String sql = "INSERT INTO users (id, email, password_hash, role_id, is_active, email_verified, phone_verified, created_at, updated_at) " +
                                 "VALUES (?, ?, ?, ?, true, true, false, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";

                    List<Object[]> batchArgs = new ArrayList<>();
                    int batchCount = 0;

                    for (int i = 0; i < toAdd; i++) {
                        batchArgs.add(new Object[]{
                            java.util.UUID.randomUUID(),
                            "testuser" + (currentCount + i) + "@bridgesoft.com",
                            pass,
                            rId
                        });

                        if (batchArgs.size() >= 500) {
                            jdbcTemplate.batchUpdate(sql, batchArgs);
                            batchCount += batchArgs.size();
                            System.out.println("[SEEDER] Progress: " + batchCount + " / " + toAdd);
                            batchArgs.clear();
                        }
                    }
                    if (!batchArgs.isEmpty()) {
                        jdbcTemplate.batchUpdate(sql, batchArgs);
                        batchCount += batchArgs.size();
                    }

                    System.out.println("[SEEDER] SUCCESS: Seeded " + batchCount + " users. Total in DB: " + userRepository.count());
                } catch (Exception e) {
                    System.err.println("[SEEDER] ERROR during bulk seeding: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                System.out.println("[SEEDER] Database already has " + currentCount + " users (>= 10000). Skipping seed.");
            }
        };
    }
}
