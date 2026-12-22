package com.commerce.commerceapp.seller.internal.dto;

import com.commerce.commerceapp.seller.ProductStatus;
import com.commerce.commerceapp.seller.ProductSummary;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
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
    public static ProductResponse from(ProductSummary summary) {
        return new ProductResponse(
                summary.id(),
                summary.sellerId(),
                summary.sku(),
                summary.name(),
                summary.description(),
                summary.category(),
                summary.price(),
                summary.currency(),
                summary.stockQuantity(),
                summary.imageUrl(),
                summary.status(),
                summary.createdAt(),
                summary.updatedAt()
        );
    }
}
