package com.commerce.commerceapp.seller.internal.services;

import com.commerce.commerceapp.seller.ProductQueryApi;
import com.commerce.commerceapp.seller.ProductStatus;
import com.commerce.commerceapp.seller.ProductSummary;
import com.commerce.commerceapp.seller.internal.models.Product;
import com.commerce.commerceapp.seller.internal.repositories.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class ProductQueryService implements ProductQueryApi {

    private final ProductRepository productRepository;

    public ProductQueryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductSummary> findActiveById(UUID productId) {
        return productRepository.findByIdAndStatus(productId, ProductStatus.ACTIVE)
                .map(SellerProductService::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductSummary> findActiveProducts(String category, Pageable pageable) {
        Page<Product> page = (category != null && !category.isBlank())
                ? productRepository.findByStatusAndCategoryIgnoreCase(ProductStatus.ACTIVE, category.trim(), pageable)
                : productRepository.findByStatus(ProductStatus.ACTIVE, pageable);
        return page.map(SellerProductService::toSummary);
    }
}
