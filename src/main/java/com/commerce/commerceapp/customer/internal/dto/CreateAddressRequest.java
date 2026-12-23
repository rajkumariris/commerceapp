package com.commerce.commerceapp.customer.internal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record CreateAddressRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
        String fullName,

        @NotBlank(message = "Phone number is required")
        @Size(min = 6, max = 30, message = "Phone number must be between 6 and 30 characters")
        String phoneNumber,

        @NotBlank(message = "Address line 1 is required")
        @Size(min = 3, max = 255, message = "Address line 1 must be between 3 and 255 characters")
        String line1,

        @Size(max = 255, message = "Address line 2 must not exceed 255 characters")
        String line2,

        @NotBlank(message = "City is required")
        @Size(min = 2, max = 100, message = "City must be between 2 and 100 characters")
        String city,

        @NotBlank(message = "State is required")
        @Size(min = 2, max = 100, message = "State must be between 2 and 100 characters")
        String state,

        @NotBlank(message = "Postal code is required")
        @Size(min = 3, max = 20, message = "Postal code must be between 3 and 20 characters")
        String postalCode,

        @NotBlank(message = "Country code is required")
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country code must be a 2-letter ISO code")
        String countryCode,

        boolean defaultAddress
) {
    public CreateAddressRequest {
        fullName = fullName == null ? null : fullName.trim();
        phoneNumber = phoneNumber == null ? null : phoneNumber.trim();
        line1 = line1 == null ? null : line1.trim();
        line2 = line2 == null ? null : line2.trim();
        city = city == null ? null : city.trim();
        state = state == null ? null : state.trim();
        postalCode = postalCode == null ? null : postalCode.trim().toUpperCase(Locale.ROOT);
        countryCode = countryCode == null ? null : countryCode.trim().toUpperCase(Locale.ROOT);
    }
}
