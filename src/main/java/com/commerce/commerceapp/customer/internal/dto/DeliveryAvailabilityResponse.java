package com.commerce.commerceapp.customer.internal.dto;

import java.util.UUID;

public record DeliveryAvailabilityResponse(
        UUID addressId,
        boolean deliverable,
        String message
) {
}
