package com.example.MehdiDemoApplication.security;

import com.example.MehdiDemoApplication.Exceptions.InvalidJwtTokenException;
import com.example.MehdiDemoApplication.model.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtil {
    @Value("${JWTKEY:https://api.openai.com/v1}")
    private String key;

    @Value("${app.jwt.expiration-minutes:120}")
    private long expirationMinutes;

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(key.getBytes());
    }

    public String generateToken(String subject, Role role) {
        return Jwts.builder().subject(subject).
                claim("role", role).
                issuedAt(new Date()).
                expiration(new Date(System.currentTimeMillis() + 1000 * 60 * expirationMinutes)).
                signWith(getSigningKey(), SignatureAlgorithm.HS256).compact();
    }

    public String getEmail(String token) {
        return decodeToken(token).getSubject();
    }

    public Role getRole(String token) {
        String role = (String) decodeToken(token).get("role");
        return Role.valueOf(role);
    }

    public String getGuestId(String token) {
        return decodeToken(token).getSubject();
    }

    public Date getTokenExpiration(String token) {
        Claims claims = decodeToken(token);
        return claims.getExpiration();
    }

    public boolean isTokenValid(String token) {
        try {
            decodeToken(token);
            return true;
        } catch (Exception exception) {
            log.error("Token validation failed: {}", exception.getLocalizedMessage());
            throw new InvalidJwtTokenException("Invalid JWT token");
        }
    }

    private Claims decodeToken(String token) {
        try {
            return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
        } catch (Exception exception) {
            log.error("Token decoding failed: {}", exception.getLocalizedMessage());
            throw new InvalidJwtTokenException("Invalid JWT token");
        }
    }
}
