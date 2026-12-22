package com.commerce.commerceapp.identity.internal.web.dto;

import com.commerce.commerceapp.identity.RoleName;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UpdateRolesRequest(
        @NotEmpty(message = "At least one role is required")
        Set<RoleName> roles
) {
}
