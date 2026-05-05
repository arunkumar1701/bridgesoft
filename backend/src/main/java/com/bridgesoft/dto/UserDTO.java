package com.bridgesoft.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

public class UserDTO {
    private UUID id;
    private String email;
    private String role;
    private String phoneNumber;
    private boolean active;
    @JsonProperty("isActive")
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    private boolean emailVerified;
    private String createdAt;
    private String lastLogin;

    public UserDTO() {}

    public UserDTO(UUID id, String email, String role, String phoneNumber, boolean isActive, boolean emailVerified, LocalDateTime createdAt, LocalDateTime lastLogin) {
        this.id = id;
        this.email = email;
        this.role = role;
        this.phoneNumber = phoneNumber;
        this.active = isActive;
        this.emailVerified = emailVerified;
        this.createdAt = convertToIST(createdAt);
        this.lastLogin = convertToIST(lastLogin);
    }

    private String convertToIST(LocalDateTime utcDateTime) {
        if (utcDateTime == null) return "Never";
        ZonedDateTime istDateTime = utcDateTime.atZone(ZoneId.of("UTC")).withZoneSameInstant(ZoneId.of("Asia/Kolkata"));
        return istDateTime.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    // isActive handled by field + JsonProperty above
    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getLastLogin() { return lastLogin; }
    public void setLastLogin(String lastLogin) { this.lastLogin = lastLogin; }
}
