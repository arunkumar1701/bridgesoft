package com.bridgesoft.security;

import com.bridgesoft.dto.AuthResponse;
import com.bridgesoft.dto.UserDTO;
import com.bridgesoft.entity.User;
import com.bridgesoft.repository.UserRepository;
import com.bridgesoft.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * OAuth / Auth Bypass Controller.
 *
 * Provides:
 *  1. A unified interface that both JWT and OAuth flows map into.
 *  2. A configurable dev-mode bypass — NEVER enabled in production.
 *
 * The bypass is isolated here so it can be deleted or disabled independently.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthBypassController {

    @Value("${auth.bypass.enabled:false}")
    private boolean bypassEnabled;

    @Value("${spring.profiles.active:default}")
    private String activeProfile;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final JwtService jwtService;

    public AuthBypassController(UserRepository userRepository, RoleRepository roleRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.jwtService = jwtService;
    }

    /**
     * POST /api/auth/dev-bypass
     *
     * Dev/test only — returns a JWT for any registered email without password.
     * Guards:
     *  - auth.bypass.enabled must be true
     *  - active profile must NOT contain "prod"
     *  - Header X-Dev-Bypass-Key must match the configured secret (optional env var)
     */
    @PostMapping("/dev-bypass")
    public ResponseEntity<?> devBypass(@RequestBody Map<String, String> body,
                                       @RequestHeader(value = "X-Dev-Bypass-Key", required = false) String bypassKey) {

        // Hard guard — never allow in production
        if (!bypassEnabled || activeProfile.contains("prod")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "Auth bypass is not enabled in this environment."));
        }

        // Optional secret key check from environment variable
        String expectedKey = System.getenv("DEV_BYPASS_KEY");
        if (expectedKey != null && !expectedKey.equals(bypassKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid bypass key."));
        }

        String email = body.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "email is required"));
        }

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "User not found: " + email));
        }

        System.out.println("[BYPASS] Dev-mode bypass login for: " + email);

        String jwt = jwtService.generateToken(user, user.getRole().getName());
        UserDTO dto = new UserDTO(user.getId(), user.getEmail(), user.getRole().getName(),
            user.getPhoneNumber(), user.isActive(), user.isEmailVerified(),
            user.getCreatedAt(), user.getLastLogin());

        return ResponseEntity.ok(new AuthResponse(jwt, dto));
    }

    /**
     * GET /api/auth/me — unified "get current user" regardless of auth method.
     * Works for both JWT and AI token sessions.
     */
    @GetMapping("/me")
    public ResponseEntity<?> me() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Object principal = auth.getPrincipal();

        if (principal instanceof User user) {
            return ResponseEntity.ok(Map.of(
                "type", "human",
                "email", user.getEmail(),
                "role", user.getRole().getName()
            ));
        }

        // AI client session
        if (principal instanceof String str && str.startsWith("ai-client:")) {
            return ResponseEntity.ok(Map.of(
                "type", "ai",
                "clientId", str.replace("ai-client:", ""),
                "scopes", auth.getAuthorities()
            ));
        }

        return ResponseEntity.ok(Map.of("type", "unknown", "principal", principal.toString()));
    }
}
