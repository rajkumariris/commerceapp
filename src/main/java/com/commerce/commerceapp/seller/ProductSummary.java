package com.commerce.commerceapp.seller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductSummary(
        UUID id,
        UUID sellerId,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        String currency,
        int stockQuantity,
        String imageUrl,
        ProductStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
