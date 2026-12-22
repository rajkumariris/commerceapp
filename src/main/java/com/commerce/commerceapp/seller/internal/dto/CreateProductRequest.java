package com.commerce.commerceapp.seller.internal.dto;

import com.commerce.commerceapp.seller.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Locale;

public record CreateProductRequest(
        @NotBlank(message = "SKU is required")
        @Size(min = 2, max = 64, message = "SKU must be between 2 and 64 characters")
        String sku,

        @NotBlank(message = "Product name is required")
        @Size(min = 2, max = 200, message = "Product name must be between 2 and 200 characters")
        String name,

        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @NotBlank(message = "Category is required")
        @Size(min = 2, max = 100, message = "Category must be between 2 and 100 characters")
        String category,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "Price must have at most 12 integer digits and 2 decimals")
        BigDecimal price,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code")
        String currency,

        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock quantity must be zero or greater")
        Integer stockQuantity,

        @Size(max = 500, message = "Image URL must not exceed 500 characters")
        String imageUrl,

        ProductStatus status
) {
    public CreateProductRequest {
        sku = sku == null ? null : sku.trim().toUpperCase(Locale.ROOT);
        name = name == null ? null : name.trim();
        description = description == null ? null : description.trim();
        category = category == null ? null : category.trim();
        currency = currency == null ? null : currency.trim().toUpperCase(Locale.ROOT);
        imageUrl = imageUrl == null ? null : imageUrl.trim();
    }
}
