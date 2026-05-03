package com.bridgesoft.security;

import com.bridgesoft.entity.AiAccessToken;
import com.bridgesoft.repository.AiAccessTokenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * AI Access Protocol Layer.
 *
 * Endpoints are under /api/ai and protected by the normal JWT auth for ADMIN only.
 * AI clients authenticate using the issued raw token in the X-AI-Token header,
 * which is validated by AiTokenFilter.
 */
@RestController
@RequestMapping("/api/ai")
public class AiAccessController {

    private final AiAccessTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    public AiAccessController(AiAccessTokenRepository tokenRepository, PasswordEncoder passwordEncoder) {
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * POST /api/ai/tokens  (requires ADMIN JWT)
     * Issues a new AI access token for a service client.
     * The raw token is returned ONCE and must be stored by the caller.
     */
    @PostMapping("/tokens")
    public ResponseEntity<Map<String, Object>> issue(@RequestBody Map<String, String> body) {
        String clientId = body.get("clientId");
        String scopes   = body.getOrDefault("scopes", "read:stats");
        String ttlDays  = body.getOrDefault("ttlDays", "30");

        if (clientId == null || clientId.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "clientId is required"));
        }

        // Generate a cryptographically secure raw token
        byte[] rawBytes = new byte[48];
        new SecureRandom().nextBytes(rawBytes);
        String rawToken = "ai_" + Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);

        AiAccessToken token = new AiAccessToken();
        token.setClientId(clientId);
        token.setTokenHash(passwordEncoder.encode(rawToken));
        token.setScopes(scopes);
        token.setExpiresAt(LocalDateTime.now().plusDays(Long.parseLong(ttlDays)));
        tokenRepository.save(token);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "clientId", clientId,
            "token", rawToken,   // shown once only
            "scopes", scopes,
            "expiresAt", token.getExpiresAt().toString(),
            "note", "Store this token securely — it will not be shown again."
        ));
    }

    /**
     * GET /api/ai/tokens  (requires ADMIN JWT)
     * Lists all AI tokens (metadata only, never raw token).
     */
    @GetMapping("/tokens")
    public ResponseEntity<List<Map<String, Object>>> list() {
        List<Map<String, Object>> result = tokenRepository.findAll().stream().map(t -> Map.<String, Object>of(
            "id", t.getId().toString(),
            "clientId", t.getClientId(),
            "scopes", t.getScopes(),
            "active", t.isActive(),
            "expiresAt", t.getExpiresAt() != null ? t.getExpiresAt().toString() : "never",
            "lastUsedAt", t.getLastUsedAt() != null ? t.getLastUsedAt().toString() : "never",
            "expired", t.isExpired()
        )).toList();
        return ResponseEntity.ok(result);
    }

    /**
     * DELETE /api/ai/tokens/{id}  (requires ADMIN JWT)
     * Revokes a token.
     */
    @DeleteMapping("/tokens/{id}")
    public ResponseEntity<Void> revoke(@PathVariable UUID id) {
        return tokenRepository.findById(id).map(t -> {
            t.setActive(false);
            tokenRepository.save(t);
            return ResponseEntity.ok().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/ai/ping  — Accessible by any valid AI token.
     * AI clients use this to verify their token works.
     */
    @GetMapping("/ping")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of("status", "ok", "message", "AI token is valid."));
    }
}
