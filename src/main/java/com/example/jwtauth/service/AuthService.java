package com.example.jwtauth.service;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AuthService {
    // Hardcoded single credential pair for demo
    private static final String USER = "admin";
    private static final String PASS = "password123";

    public boolean verify(String username, String password) {
        return USER.equals(username) && PASS.equals(password);
    }

    public Map<String, Object> defaultClaims(String username) {
        return Map.of("role", "ADMIN", "displayName", "System Admin");
    }
}
