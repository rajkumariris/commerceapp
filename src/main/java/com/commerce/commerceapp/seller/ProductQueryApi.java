package com.commerce.commerceapp.seller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface ProductQueryApi {

    Optional<ProductSummary> findActiveById(UUID productId);

    Page<ProductSummary> findActiveProducts(String category, Pageable pageable);
}
