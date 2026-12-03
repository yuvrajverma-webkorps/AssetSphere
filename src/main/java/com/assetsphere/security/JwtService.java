package com.assetsphere.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    @Value("${application.security.jwt.secret-key}")
    private String secretKey;
    @Value("${application.security.jwt.expiration:86400000}")
    private long expiration;

    private static int rolePriority(String role) {
        return switch (role) {
            case "SUPER_ADMIN" -> 0;
            case "IT_ADMIN" -> 1;
            case "ASSET_MANAGER" -> 2;
            case "FINANCE_ADMIN" -> 3;
            case "IT_SUPPORT" -> 4;
            default -> 5;
        };
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    }

    public String generateToken(UUID userId, String email, String role) {
        return generateToken(userId, email, java.util.List.of(role), java.util.List.of());
    }

    public String generateToken(UUID userId, String email, java.util.Collection<String> roles) {
        return generateToken(userId, email, roles, java.util.List.of());
    }

    public String generateToken(UUID userId,
                                String email,
                                java.util.Collection<String> roles,
                                java.util.Collection<String> permissions) {
        Date now = new Date();
        String primary = roles.stream().sorted(java.util.Comparator.comparingInt(JwtService::rolePriority)).findFirst().orElse(
            "EMPLOYEE");
        return Jwts.builder().subject(userId.toString()).claim("email", email).claim("role", primary).claim("roles",
            roles).claim("permissions",
            permissions).issuedAt(now).expiration(new Date(now.getTime() + expiration)).signWith(signingKey()).compact();
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parser().verifyWith(signingKey()).build().parseSignedClaims(token).getPayload();
    }
}
