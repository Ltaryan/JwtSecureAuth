package com.example.jwtauth.dto;

import java.time.Instant;

public class LoginResponse {
    private String token;
    private Instant expiresAt;
    private String username;

    public LoginResponse(String token, Instant expiresAt, String username) {
        this.token = token;
        this.expiresAt = expiresAt;
        this.username = username;
    }

    public String getToken() { return token; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getUsername() { return username; }
}
