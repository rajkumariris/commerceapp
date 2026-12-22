package com.commerce.commerceapp.identity;

import java.util.Optional;
import java.util.UUID;

public interface IdentityQueryApi {

    Optional<UserSummary> findById(UUID userId);

    Optional<UserSummary> findByEmail(String email);
}
