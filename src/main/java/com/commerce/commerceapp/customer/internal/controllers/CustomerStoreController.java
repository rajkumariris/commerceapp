package com.commerce.commerceapp.customer.internal.controllers;

import com.commerce.commerceapp.customer.internal.dto.StoreProductResponse;
import com.commerce.commerceapp.customer.internal.services.CustomerStoreService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/store/products")
public class CustomerStoreController {

    private final CustomerStoreService customerStoreService;

    public CustomerStoreController(CustomerStoreService customerStoreService) {
        this.customerStoreService = customerStoreService;
    }

    @GetMapping
    public ResponseEntity<Page<StoreProductResponse>> listProducts(
            @RequestParam(required = false) String category,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(customerStoreService.listAvailableProducts(category, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StoreProductResponse> getProduct(@PathVariable UUID id) {
        return ResponseEntity.ok(customerStoreService.getAvailableProduct(id));
    }
}
