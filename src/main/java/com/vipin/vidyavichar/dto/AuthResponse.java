package com.vipin.vidyavichar.dto;

/**
 * Response body returned after successful login.
 */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserResponse user
) {
    public AuthResponse(String token, long expiresInMs, UserResponse user) {
        this(token, "Bearer", expiresInMs, user);
    }
}
