package com.commerce.commerceapp.identity;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserRolesUpdatedEvent(
        UUID userId,
        Set<RoleName> roles,
        Instant occurredAt
) {
}
