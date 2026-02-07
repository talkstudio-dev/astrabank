package com.example.banking.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import javax.annotation.PostConstruct;
import javax.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.List;

@ApplicationScoped
public class JwtService {
    private static final String SECRET_PROPERTY = "banking.jwt.secret";
    private static final String ISSUER_PROPERTY = "banking.jwt.issuer";
    private static final String TTL_PROPERTY = "banking.jwt.ttlSeconds";
    private static final String SECRET_ENV = "BANKING_JWT_SECRET";

    private Key key;
    private String issuer;
    private long ttlSeconds;

    @PostConstruct
    public void init() {
        String secret = System.getProperty(SECRET_PROPERTY);
        if (secret == null || secret.trim().isEmpty()) {
            secret = System.getenv(SECRET_ENV);
        }
        if (secret == null || secret.trim().isEmpty()) {
            throw new IllegalStateException("Missing JWT secret, set " + SECRET_PROPERTY + " or " + SECRET_ENV);
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 bytes");
        }
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        issuer = System.getProperty(ISSUER_PROPERTY, "banking-api");
        ttlSeconds = Long.parseLong(System.getProperty(TTL_PROPERTY, "3600"));
    }

    public String issueToken(String subject, String email, List<String> roles) {
        Date now = new Date();
        Date expiresAt = new Date(now.getTime() + (ttlSeconds * 1000));
        return Jwts.builder()
                .setSubject(subject)
                .setIssuer(issuer)
                .setIssuedAt(now)
                .setExpiration(expiresAt)
                .claim("email", email)
                .claim("roles", roles)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Jws<Claims> parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .requireIssuer(issuer)
                .build()
                .parseClaimsJws(token);
    }

    public long getTtlSeconds() {
        return ttlSeconds;
    }
}
