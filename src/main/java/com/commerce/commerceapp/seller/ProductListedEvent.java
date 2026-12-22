package com.commerce.commerceapp.seller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductListedEvent(
        UUID productId,
        UUID sellerId,
        String sku,
        String name,
        BigDecimal price,
        String currency,
        int stockQuantity,
        ProductStatus status,
        Instant occurredAt
) {
}
