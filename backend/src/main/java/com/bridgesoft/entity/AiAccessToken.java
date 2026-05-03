package com.bridgesoft.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a scoped access token for AI/service clients.
 * These are separate from human JWT sessions.
 */
@Entity
@Table(name = "ai_access_tokens", indexes = {
    @Index(name = "idx_ai_token_hash", columnList = "token_hash"),
    @Index(name = "idx_ai_token_client", columnList = "client_id")
})
public class AiAccessToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /** Human-readable service/AI client name */
    @Column(name = "client_id", nullable = false, length = 80)
    private String clientId;

    /** Bcrypt-hashed token — never store raw */
    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    /**
     * Comma-separated scopes, e.g. "read:users,read:stats"
     * Keeps the schema DB-agnostic (no JSON array type dependency).
     */
    @Column(nullable = false, length = 500)
    private String scopes;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;

    public AiAccessToken() {
        this.createdAt = LocalDateTime.now();
    }

    // --- Getters / Setters ---
    public UUID getId() { return id; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public String getScopes() { return scopes; }
    public void setScopes(String scopes) { this.scopes = scopes; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getLastUsedAt() { return lastUsedAt; }
    public void setLastUsedAt(LocalDateTime lastUsedAt) { this.lastUsedAt = lastUsedAt; }

    public boolean isExpired() {
        return expiresAt != null && LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean hasScope(String scope) {
        if (scopes == null || scopes.isBlank()) return false;
        for (String s : scopes.split(",")) {
            if (s.trim().equalsIgnoreCase(scope)) return true;
        }
        return false;
    }
}
