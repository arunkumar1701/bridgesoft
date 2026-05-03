package com.bridgesoft.controller;

import com.bridgesoft.dto.AuthRequest;
import com.bridgesoft.dto.AuthResponse;
import com.bridgesoft.dto.UserDTO;
import com.bridgesoft.entity.User;
import com.bridgesoft.entity.Role;
import com.bridgesoft.repository.UserRepository;
import com.bridgesoft.repository.RoleRepository;
import com.bridgesoft.repository.AuditLogRepository;
import com.bridgesoft.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService, 
                          UserRepository userRepository, RoleRepository roleRepository,
                          AuditLogRepository auditLogRepository, PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody AuthRequest request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        String ipAddress = httpRequest.getRemoteAddr();
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );
            
            User user = userRepository.findByEmail(request.getEmail()).orElseThrow();
            user.setLastLogin(java.time.LocalDateTime.now());
            userRepository.save(user);

            String jwt = jwtService.generateToken(user, user.getRole().getName());

            // Audit Log
            auditLogRepository.save(new com.bridgesoft.entity.AuditLog(
                user, "LOGIN", "SESSION", "success", ipAddress, java.util.Map.of("email", user.getEmail())
            ));

            UserDTO userDto = new UserDTO(user.getId(), user.getEmail(), user.getRole().getName(),
                    user.getPhoneNumber(), user.isActive(), user.isEmailVerified(), 
                    user.getCreatedAt(), user.getLastLogin());

            return ResponseEntity.ok(new AuthResponse(jwt, userDto));
        } catch (Exception e) {
            auditLogRepository.save(new com.bridgesoft.entity.AuditLog(
                null, "LOGIN", "SESSION", "failure", ipAddress, java.util.Map.of("email", request.getEmail(), "error", e.getMessage())
            ));
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping("/social-login")
    public ResponseEntity<AuthResponse> socialLogin(@RequestBody java.util.Map<String, String> request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        String email = request.get("email");
        String ipAddress = httpRequest.getRemoteAddr();

        try {
            java.util.Optional<User> optionalUser = userRepository.findByEmail(email);
            User user;

            if (optionalUser.isPresent()) {
                user = optionalUser.get();
                user.setLastLogin(java.time.LocalDateTime.now());
                userRepository.save(user);
            } else {
                Role userRole = roleRepository.findByName("USER").orElseThrow();
                user = new User(email, passwordEncoder.encode(java.util.UUID.randomUUID().toString()), userRole);
                user.setActive(true);
                user.setEmailVerified(true);
                user = userRepository.save(user);
            }

            String jwt = jwtService.generateToken(user, user.getRole().getName());

            auditLogRepository.save(new com.bridgesoft.entity.AuditLog(
                user, "SOCIAL_LOGIN", "SESSION", "success", ipAddress, java.util.Map.of("email", user.getEmail())
            ));

            UserDTO userDto = new UserDTO(user.getId(), user.getEmail(), user.getRole().getName(),
                    user.getPhoneNumber(), user.isActive(), user.isEmailVerified(), 
                    user.getCreatedAt(), user.getLastLogin());

            return ResponseEntity.ok(new AuthResponse(jwt, userDto));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody java.util.Map<String, String> request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        String email = request.get("email");
        String password = request.get("password");
        String phoneNumber = request.get("phoneNumber");
        String roleStr = request.get("role");
        String ipAddress = httpRequest.getRemoteAddr();

        if (userRepository.findByEmail(email).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        Role userRole = roleRepository.findByName(roleStr != null ? roleStr : "USER").orElseGet(() -> roleRepository.findByName("USER").orElseThrow());
        User user = new User(email, passwordEncoder.encode(password), userRole);
        user.setPhoneNumber(phoneNumber);
        user.setActive(true);
        user.setEmailVerified(true); // Since they verified via OTP phone already
        
        User savedUser = userRepository.save(user);

        String jwt = jwtService.generateToken(savedUser, savedUser.getRole().getName());

        // Audit Log
        auditLogRepository.save(new com.bridgesoft.entity.AuditLog(
            savedUser, "REGISTER", "USER", "success", ipAddress, java.util.Map.of("email", savedUser.getEmail())
        ));

        UserDTO userDto = new UserDTO(savedUser.getId(), savedUser.getEmail(), savedUser.getRole().getName(),
                savedUser.getPhoneNumber(), savedUser.isActive(), savedUser.isEmailVerified(), 
                savedUser.getCreatedAt(), savedUser.getLastLogin());

        return ResponseEntity.ok(new AuthResponse(jwt, userDto));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        // In JWT, logout is often handled client-side by deleting the token.
        // We can log it if session tracking is needed.
        return ResponseEntity.ok().build();
    }
}
