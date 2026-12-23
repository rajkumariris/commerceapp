package com.commerce.commerceapp.customer.internal.services;

import com.commerce.commerceapp.customer.internal.dto.StoreProductResponse;
import com.commerce.commerceapp.seller.ProductQueryApi;
import com.commerce.commerceapp.seller.ProductSummary;
import com.commerce.commerceapp.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CustomerStoreService {

    private final ProductQueryApi productQueryApi;

    public CustomerStoreService(ProductQueryApi productQueryApi) {
        this.productQueryApi = productQueryApi;
    }

    @Transactional(readOnly = true)
    public Page<StoreProductResponse> listAvailableProducts(String category, Pageable pageable) {
        return productQueryApi.findActiveProducts(category, pageable)
                .map(StoreProductResponse::from);
    }

    @Transactional(readOnly = true)
    public StoreProductResponse getAvailableProduct(UUID productId) {
        ProductSummary summary = productQueryApi.findActiveById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("PRODUCT_NOT_FOUND", "Product not found"));
        return StoreProductResponse.from(summary);
    }
}
