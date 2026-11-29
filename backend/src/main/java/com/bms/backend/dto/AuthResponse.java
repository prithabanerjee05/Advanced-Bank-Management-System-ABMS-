package com.bms.backend.dto;

public class AuthResponse {
    private String token;
    private String tokenType = "Bearer";
    private Integer userId;
    private String username;
    private String role;
    private String fullName;

    public AuthResponse() {}

    public AuthResponse(String token, Integer userId, String username, String role, String fullName) {
        this.token = token;
        this.userId = userId;
        this.username = username;
        this.role = role;
        this.fullName = fullName;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getTokenType() { return tokenType; }
    public void setTokenType(String tokenType) { this.tokenType = tokenType; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
}
