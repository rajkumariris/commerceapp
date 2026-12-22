package com.commerce.commerceapp.identity.internal.web.dto;

import com.commerce.commerceapp.identity.RoleName;
import com.commerce.commerceapp.identity.UserSummary;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        boolean enabled,
        Set<RoleName> roles,
        Instant createdAt
) {
    public static UserResponse from(UserSummary summary) {
        return new UserResponse(
                summary.id(),
                summary.email(),
                summary.fullName(),
                summary.enabled(),
                summary.roles(),
                summary.createdAt()
        );
    }
}
