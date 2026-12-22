package com.commerce.commerceapp.identity.internal.services;

import com.commerce.commerceapp.identity.IdentityQueryApi;
import com.commerce.commerceapp.identity.UserSummary;
import com.commerce.commerceapp.identity.internal.models.User;
import com.commerce.commerceapp.identity.internal.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class IdentityQueryService implements IdentityQueryApi {

    private final UserRepository userRepository;

    public IdentityQueryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findById(UUID userId) {
        return userRepository.findById(userId).map(AuthService::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserSummary> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmail(User.normalizeEmail(email)).map(AuthService::toSummary);
    }
}
