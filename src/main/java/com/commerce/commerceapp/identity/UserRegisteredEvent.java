package com.commerce.commerceapp.identity;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserRegisteredEvent(
        UUID userId,
        String email,
        String fullName,
        Set<RoleName> roles,
        Instant occurredAt
) {
}
