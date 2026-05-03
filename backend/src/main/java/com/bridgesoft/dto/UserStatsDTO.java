package com.bridgesoft.dto;

import java.util.Map;

public class UserStatsDTO {
    private long totalUsers;
    private long activeUsers;
    private long newUsersLast7Days;
    private long newUsersLast30Days;
    private Map<String, Long> roleDistribution;
    private String systemHealth;
    private Map<String, Long> apiUsage; // Mocked as requested

    public UserStatsDTO() {}

    public UserStatsDTO(long totalUsers, long activeUsers, long newUsersLast7Days, long newUsersLast30Days, Map<String, Long> roleDistribution, String systemHealth, Map<String, Long> apiUsage) {
        this.totalUsers = totalUsers;
        this.activeUsers = activeUsers;
        this.newUsersLast7Days = newUsersLast7Days;
        this.newUsersLast30Days = newUsersLast30Days;
        this.roleDistribution = roleDistribution;
        this.systemHealth = systemHealth;
        this.apiUsage = apiUsage;
    }

    // Getters and Setters
    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }
    public long getActiveUsers() { return activeUsers; }
    public void setActiveUsers(long activeUsers) { this.activeUsers = activeUsers; }
    public long getNewUsersLast7Days() { return newUsersLast7Days; }
    public void setNewUsersLast7Days(long newUsersLast7Days) { this.newUsersLast7Days = newUsersLast7Days; }
    public long getNewUsersLast30Days() { return newUsersLast30Days; }
    public void setNewUsersLast30Days(long newUsersLast30Days) { this.newUsersLast30Days = newUsersLast30Days; }
    public Map<String, Long> getRoleDistribution() { return roleDistribution; }
    public void setRoleDistribution(Map<String, Long> roleDistribution) { this.roleDistribution = roleDistribution; }
    public String getSystemHealth() { return systemHealth; }
    public void setSystemHealth(String systemHealth) { this.systemHealth = systemHealth; }
    public Map<String, Long> getApiUsage() { return apiUsage; }
    public void setApiUsage(Map<String, Long> apiUsage) { this.apiUsage = apiUsage; }
}
