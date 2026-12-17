package com.secura.dnft.security;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtilServices {

	
	// Must be at least 32 characters (256 bits) for HS256
    @Value("${jwt.secret:mysecretkeymysecretkeymysecretkey123456}")
    private String secret;

    // 7 minutes in milliseconds (7 * 60 * 1000)
    @Value("${jwt.access-token.expiration-ms:180000}")
    private long accessTokenExpirationMs;

    // 7 days in milliseconds (7 * 24 * 60 * 60 * 1000)
    @Value("${jwt.refresh-token.expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    
    
    /**
     * 1. Generate Short-Lived Access Token with Custom Claims
     */
    public String generateAccessToken(
            String profileId,
            String apartmentId,
            String role,
            String position,
            String flatId
    ) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("tokenType", "ACCESS");
        claims.put("userId", profileId);
        claims.put("apartmentId", apartmentId);
        claims.put("role", role);
        claims.put("position", position);

        if (flatId != null && !flatId.isBlank()) {
            claims.put("flatId", flatId);
        }

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(profileId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenExpirationMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }
    
    public String generateTempLoginOTPToken(
            String profileId, boolean loginOtpValidated,String device, String locationIp
    ) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("tokenType", "ACCESS");
        claims.put("userId", profileId);
        claims.put("loginOtpValidated", loginOtpValidated);
        claims.put("device", device);
        claims.put("locationIp", locationIp);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(profileId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + accessTokenExpirationMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }
    
    public String generateRefreshToken(String profileId,
            String apartmentId,
            String role,
            String position,
            String flatId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("tokenType", "REFRESH");
        claims.put("userId", profileId);
        claims.put("apartmentId", apartmentId);
        claims.put("role", role);
        claims.put("position", position);
        if (flatId != null && !flatId.isBlank()) {
            claims.put("flatId", flatId);
        }


        return Jwts.builder()
                .setClaims(claims)
                .setSubject(profileId)
                .setId(UUID.randomUUID().toString())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshTokenExpirationMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }
    
    public JwtUserClaims extractAllUserClaims(String token) {
        Claims claims = parseClaims(token);
        return new JwtUserClaims(
                claims.getSubject(),
                claims.get("userId", String.class),
                claims.get("apartmentId", String.class),
                claims.get("role", String.class),
                claims.get("position", String.class),
                claims.get("flatId", String.class)
        );// Returns null safely if absent
    }
    
    public String extractProfileId(String token) {
        return parseClaims(token).getSubject();
    }

    public Date extractExpiration(String token) {
        return parseClaims(token).getExpiration();
    }
    
    public boolean validateAccessToken(String token) {
        try {
            Claims claims = parseClaims(token);
            return "ACCESS".equals(claims.get("tokenType", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
    
    /**
     * 5. Validate Refresh Token (verifies signature, expiry, and ensures it IS a refresh token)
     */
    public boolean validateRefreshToken(String token) {
        try {
            Claims claims = parseClaims(token);
            
            return "REFRESH".equals(claims.get("tokenType", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
    
    public boolean valdiateLoginOtp(String token,String userId,String device,String locationIp) {
    	boolean loginOtpValidated=false;
    	Claims claims = parseClaims(token);
        String tokenUserId= claims.get("userId", String.class);
        loginOtpValidated=  claims.get("loginOtpValidated", Boolean.class);
        String tokendevice= claims.get("device", String.class);
        String tokenLocationIp= claims.get("locationIp", String.class);
        if(loginOtpValidated && tokenUserId.equals(userId) && tokendevice.equals(device) &&tokenLocationIp.equals(locationIp) ) {
        	 return loginOtpValidated;
    	}
    	
        return loginOtpValidated;
    }
}
