package com.commerce.commerceapp.customer.internal.dto;

import com.commerce.commerceapp.seller.ProductSummary;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StoreProductResponse(
        UUID id,
        UUID sellerId,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        String currency,
        int stockQuantity,
        boolean inStock,
        String imageUrl,
        Instant listedAt
) {
    public static StoreProductResponse from(ProductSummary summary) {
        return new StoreProductResponse(
                summary.id(),
                summary.sellerId(),
                summary.sku(),
                summary.name(),
                summary.description(),
                summary.category(),
                summary.price(),
                summary.currency(),
                summary.stockQuantity(),
                summary.stockQuantity() > 0,
                summary.imageUrl(),
                summary.createdAt()
        );
    }
}
