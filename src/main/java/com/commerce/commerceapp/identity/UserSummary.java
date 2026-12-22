package com.commerce.commerceapp.identity;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserSummary(
        UUID id,
        String email,
        String fullName,
        boolean enabled,
        Set<RoleName> roles,
        Instant createdAt
) {
}
