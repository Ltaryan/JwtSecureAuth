package com.example.jwtauth.dto;

import java.util.Map;

public class AuthResponse {
    private boolean valid;
    private String username;
    private Map<String, Object> claims;

    public AuthResponse(boolean valid, String username, Map<String, Object> claims) {
        this.valid = valid;
        this.username = username;
      this.claims = claims;
    }

    public boolean isValid() { return valid; }
    public String getUsername() { return username; }
    public Map<String, Object> getClaims() { return claims; }
}
