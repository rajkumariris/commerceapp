package com.commerce.commerceapp.seller.internal.repositories;

import com.commerce.commerceapp.seller.ProductStatus;
import com.commerce.commerceapp.seller.internal.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    boolean existsBySellerIdAndSku(UUID sellerId, String sku);

    Optional<Product> findByIdAndSellerId(UUID id, UUID sellerId);

    Optional<Product> findByIdAndStatus(UUID id, ProductStatus status);

    Page<Product> findBySellerId(UUID sellerId, Pageable pageable);

    Page<Product> findBySellerIdAndStatus(UUID sellerId, ProductStatus status, Pageable pageable);

    Page<Product> findBySellerIdAndCategoryIgnoreCase(UUID sellerId, String category, Pageable pageable);

    Page<Product> findBySellerIdAndStatusAndCategoryIgnoreCase(
            UUID sellerId,
            ProductStatus status,
            String category,
            Pageable pageable
    );

    Page<Product> findByStatus(ProductStatus status, Pageable pageable);

    Page<Product> findByStatusAndCategoryIgnoreCase(ProductStatus status, String category, Pageable pageable);
}
