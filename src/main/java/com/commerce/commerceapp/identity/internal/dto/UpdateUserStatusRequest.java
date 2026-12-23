package com.commerce.commerceapp.identity.internal.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "enabled flag is required")
        Boolean enabled
) {
}
