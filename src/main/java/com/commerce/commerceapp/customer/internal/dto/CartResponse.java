package com.commerce.commerceapp.customer.internal.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CartResponse(
        UUID cartId,
        UUID customerId,
        List<CartItemResponse> items,
        int totalItems,
        BigDecimal totalAmount,
        String currency
) {
}
