package com.commerce.commerceapp.customer.internal.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemResponse(
        UUID productId,
        String sku,
        String name,
        BigDecimal unitPrice,
        String currency,
        int quantity,
        BigDecimal lineTotal,
        int availableStock,
        boolean available,
        String imageUrl
) {
}
