package com.commerce.commerceapp.customer.internal.dto;

import com.commerce.commerceapp.customer.internal.models.OrderItem;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(
        UUID productId,
        String sku,
        String productName,
        BigDecimal unitPrice,
        String currency,
        int quantity,
        BigDecimal lineTotal
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getProductId(),
                item.getSku(),
                item.getProductName(),
                item.getUnitPrice(),
                item.getCurrency(),
                item.getQuantity(),
                item.getLineTotal()
        );
    }
}
