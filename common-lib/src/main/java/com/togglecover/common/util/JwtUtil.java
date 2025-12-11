package com.togglecover.common.util;

import com.togglecover.common.dto.JwtToken;
import com.togglecover.common.exception.JwtTokenMalformedException;
import com.togglecover.common.exception.JwtTokenMissingException;
import io.jsonwebtoken.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtil {

    @Value("${spring.security.jwt.secret:togglecover-secret-key}")
    private String jwtSecret;

    @Value("${spring.security.jwt.expiration:86400000}") // 24 hours in milliseconds
    private long jwtExpiration;

    @Value("${spring.security.jwt.refresh-expiration:604800000}") // 7 days in milliseconds
    private long refreshTokenExpiration;

    @Value("${spring.security.jwt.issuer:togglecover}")
    private String issuer;

    public JwtToken generateToken(String userId, String phone, String role) {
        return generateToken(userId, phone, role, "ACCESS", jwtExpiration);
    }

    public JwtToken generateRefreshToken(String userId, String phone, String role) {
        return generateToken(userId, phone, role, "REFRESH", refreshTokenExpiration);
    }

    private JwtToken generateToken(String userId, String phone, String role, String tokenType, long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("phone", phone);
        claims.put("role", role);
        claims.put("type", tokenType);

        String token = Jwts.builder()
                .setClaims(claims)
                .setSubject(userId)
                .setIssuer(issuer)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(SignatureAlgorithm.HS512, jwtSecret)
                .compact();

        return JwtToken.builder()
                .token(token)
                .userId(userId)
                .phone(phone)
                .role(role)
                .tokenType(tokenType)
                .issuedAt(now)
                .expiresAt(expiryDate)
                .expiresIn(expiryDate.getTime() - now.getTime())
                .build();
    }

    public JwtToken validateToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .setSigningKey(jwtSecret)
                    .parseClaimsJws(token)
                    .getBody();

            String tokenType = claims.get("type", String.class);
            if (tokenType == null) {
                tokenType = "ACCESS"; // Default for backward compatibility
            }

            return JwtToken.builder()
                    .token(token)
                    .userId(claims.get("userId", String.class))
                    .phone(claims.get("phone", String.class))
                    .role(claims.get("role", String.class))
                    .tokenType(tokenType)
                    .issuedAt(claims.getIssuedAt())
                    .expiresAt(claims.getExpiration())
                    .expiresIn(claims.getExpiration().getTime() - claims.getIssuedAt().getTime())
                    .build();

        } catch (SignatureException ex) {
            throw new JwtTokenMalformedException("Invalid JWT signature");
        } catch (MalformedJwtException ex) {
            throw new JwtTokenMalformedException("Invalid JWT token");
        } catch (ExpiredJwtException ex) {
            throw new JwtTokenMalformedException("Expired JWT token");
        } catch (UnsupportedJwtException ex) {
            throw new JwtTokenMalformedException("Unsupported JWT token");
        } catch (IllegalArgumentException ex) {
            throw new JwtTokenMissingException("JWT claims string is empty");
        }
    }

    public String getUserIdFromToken(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        return claims.get("userId", String.class);
    }

    public String getPhoneFromToken(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        return claims.get("phone", String.class);
    }

    public String getRoleFromToken(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        return claims.get("role", String.class);
    }

    public String getTokenType(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        return claims.get("type", String.class);
    }

    public boolean isTokenValid(String token) {
        try {
            Jwts.parser().setSigningKey(jwtSecret).parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isRefreshToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .setSigningKey(jwtSecret)
                    .parseClaimsJws(token)
                    .getBody();
            String tokenType = claims.get("type", String.class);
            return "REFRESH".equals(tokenType);
        } catch (Exception e) {
            return false;
        }
    }

    public Date getExpirationDateFromToken(String token) {
        Claims claims = Jwts.parser()
                .setSigningKey(jwtSecret)
                .parseClaimsJws(token)
                .getBody();
        return claims.getExpiration();
    }

    public long getTimeUntilExpiration(String token) {
        Date expiration = getExpirationDateFromToken(token);
        Date now = new Date();
        return expiration.getTime() - now.getTime();
    }

    public long getJwtExpiration() {
        return jwtExpiration;
    }

    public long getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }
}