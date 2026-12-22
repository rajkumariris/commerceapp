package com.commerce.commerceapp.identity.internal.web.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "enabled flag is required")
        Boolean enabled
) {
}
