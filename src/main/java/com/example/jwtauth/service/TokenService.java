package com.example.jwtauth.service;

import com.example.jwtauth.config.JwtProperties;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenService {
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    private final JwtProperties props;
    private final SecretKey key;

    // Active token whitelist (no DB): remove on logout; check on /auth
    private final Set<String> activeTokens = ConcurrentHashMap.newKeySet();

    public TokenService(JwtProperties props) {
        this.props = props;
        this.key = Keys.hmacShaKeyFor(props.getSecret().getBytes());
    }

    public String generateToken(String username, Map<String, Object> extraClaims) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(props.getExpirationMinutes() * 60L);

        String jws = Jwts.builder()
                .setSubject(username)
                .addClaims(extraClaims == null ? Collections.emptyMap() : extraClaims)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(exp))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();

        activeTokens.add(jws);
        log.info("Generated token for user='{}', exp='{}'", username, exp);
        return jws;
    }

    public Jws<Claims> parseToken(String token) {
        return Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(token);
    }

    public boolean isActive(String token) {
        return activeTokens.contains(token);
    }

    public void revoke(String token) {
        if (token != null && activeTokens.remove(token)) {
            log.info("Revoked token");
        }
    }

    public Instant expiration(String token) {
        try {
            Date exp = parseToken(token).getBody().getExpiration();
            return exp.toInstant();
        } catch (JwtException e) {
            return null;
        }
    }
}
