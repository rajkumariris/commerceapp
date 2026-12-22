package com.commerce.commerceapp.seller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductUpdatedEvent(
        UUID productId,
        UUID sellerId,
        String name,
        BigDecimal price,
        String currency,
        int stockQuantity,
        ProductStatus status,
        Instant occurredAt
) {
}
