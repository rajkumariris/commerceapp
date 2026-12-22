package com.commerce.commerceapp.identity.internal.dto;

import com.commerce.commerceapp.identity.internal.services.AuthService;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        String refreshToken,
        UserResponse user
) {
    public static AuthResponse from(AuthService.AuthResult result) {
        return new AuthResponse(
                result.accessToken(),
                "Bearer",
                result.expiresInSeconds(),
                result.refreshToken(),
                UserResponse.from(result.user())
        );
    }
}
