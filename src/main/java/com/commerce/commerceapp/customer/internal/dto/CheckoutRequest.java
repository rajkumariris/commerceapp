package com.commerce.commerceapp.customer.internal.dto;

import java.util.UUID;

public record CheckoutRequest(
        UUID addressId
) {
}
