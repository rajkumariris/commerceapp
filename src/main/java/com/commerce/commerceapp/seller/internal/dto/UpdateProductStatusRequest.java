package com.commerce.commerceapp.seller.internal.dto;

import com.commerce.commerceapp.seller.ProductStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateProductStatusRequest(
        @NotNull(message = "Product status is required")
        ProductStatus status
) {
}
