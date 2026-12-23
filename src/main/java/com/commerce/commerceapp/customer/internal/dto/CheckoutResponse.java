package com.commerce.commerceapp.customer.internal.dto;

import com.commerce.commerceapp.customer.internal.models.CustomerOrder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CheckoutResponse(
        UUID orderId,
        UUID customerId,
        UUID addressId,
        String status,
        BigDecimal totalAmount,
        String currency,
        List<OrderItemResponse> items,
        Instant createdAt
) {
    public static CheckoutResponse from(CustomerOrder order) {
        return new CheckoutResponse(
                order.getId(),
                order.getCustomerId(),
                order.getAddressId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCurrency(),
                order.getItems().stream().map(OrderItemResponse::from).toList(),
                order.getCreatedAt()
        );
    }
}
