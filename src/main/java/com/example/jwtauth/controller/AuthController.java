package com.example.jwtauth.controller;

import com.example.jwtauth.dto.AuthResponse;
import com.example.jwtauth.dto.LoginRequest;
import com.example.jwtauth.dto.LoginResponse;
import com.example.jwtauth.service.AuthService;
import com.example.jwtauth.service.TokenService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final TokenService tokenService;

    public AuthController(AuthService authService, TokenService tokenService) {
        this.authService = authService;
        this.tokenService = tokenService;
    }

    // POST /login: returns JWT if hardcoded creds are correct
    @PostMapping("/login")
    @RateLimiter(name = "loginRL")
    @CircuitBreaker(name = "loginCB", fallbackMethod = "loginFallback")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        log.debug("Login attempt for username={}", request.getUsername());
        if (!authService.verify(request.getUsername(), request.getPassword())) {
            log.warn("Invalid login for username={}", request.getUsername());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid username or password"));
        }

        String token = tokenService.generateToken(
                request.getUsername(),
                authService.defaultClaims(request.getUsername())
        );
        Instant exp = tokenService.expiration(token);

        return ResponseEntity.ok(new LoginResponse(token, exp, request.getUsername()));
    }

    // Fallback if rate limited or circuit open
    public ResponseEntity<?> loginFallback(@Valid @RequestBody LoginRequest request, Throwable ex) {
        log.error("loginFallback triggered: {}", ex.toString());

        if (ex instanceof io.github.resilience4j.ratelimiter.RequestNotPermitted) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Too many login attempts. Please try again later."));
        }

        if (ex instanceof io.github.resilience4j.circuitbreaker.CallNotPermittedException) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Login service temporarily unavailable. Try again later."));
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Unexpected error"));
    }


    // GET /auth: validate token and return decoded info
    @GetMapping("/auth")
    public ResponseEntity<?> auth(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        String token = extractBearer(authHeader);
        if (token == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Missing Bearer token"));
        }

        try {
            if (!tokenService.isActive(token)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Token not active (logged out)"));
            }

            Jws<Claims> jws = tokenService.parseToken(token);
            Claims claims = jws.getBody();
            String username = claims.getSubject();

            return ResponseEntity.ok(new AuthResponse(true, username, claims));
        } catch (JwtException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid or expired token"));
        }
    }

    // POST /logout: revoke the token (from Authorization header or JSON body {token:...})
    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody(required = false) Map<String, String> body
    ) {
        String token = extractBearer(authHeader);
        if (token == null && body != null) token = body.get("token");
        if (token == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Provide token in Authorization: Bearer <token> or body {token}"));
        }

        tokenService.revoke(token);
        return ResponseEntity.ok(Map.of("message", "Logged out"));
    }

    private String extractBearer(String authHeader) {
        if (authHeader == null) return null;
        if (!authHeader.startsWith("Bearer ")) return null;
        return authHeader.substring(7);
    }
}
