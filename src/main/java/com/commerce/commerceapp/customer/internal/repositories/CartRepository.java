package com.commerce.commerceapp.customer.internal.repositories;

import com.commerce.commerceapp.customer.internal.models.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository extends JpaRepository<Cart, UUID> {

    Optional<Cart> findByCustomerId(UUID customerId);
}
