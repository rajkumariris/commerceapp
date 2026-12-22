package com.commerce.commerceapp.seller.internal.controllers;

import com.commerce.commerceapp.seller.ProductStatus;
import com.commerce.commerceapp.seller.ProductSummary;
import com.commerce.commerceapp.seller.internal.dto.CreateProductRequest;
import com.commerce.commerceapp.seller.internal.dto.ProductResponse;
import com.commerce.commerceapp.seller.internal.dto.UpdateProductRequest;
import com.commerce.commerceapp.seller.internal.dto.UpdateProductStatusRequest;
import com.commerce.commerceapp.seller.internal.dto.UpdateProductStockRequest;
import com.commerce.commerceapp.seller.internal.services.SellerProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/seller/products")
@PreAuthorize("hasRole('SELLER')")
public class SellerProductController {

    private final SellerProductService sellerProductService;

    public SellerProductController(SellerProductService sellerProductService) {
        this.sellerProductService = sellerProductService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody CreateProductRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ProductSummary created = sellerProductService.createProduct(
                extractSellerId(jwt),
                request.sku(),
                request.name(),
                request.description(),
                request.category(),
                request.price(),
                request.currency(),
                request.stockQuantity(),
                request.imageUrl(),
                request.status()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(ProductResponse.from(created));
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>> listProducts(
            @RequestParam(required = false) ProductStatus status,
            @RequestParam(required = false) String category,
            @PageableDefault(size = 20) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Page<ProductResponse> page = sellerProductService
                .listSellerProducts(extractSellerId(jwt), status, category, pageable)
                .map(ProductResponse::from);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ProductSummary product = sellerProductService.getSellerProduct(extractSellerId(jwt), id);
        return ResponseEntity.ok(ProductResponse.from(product));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ProductSummary updated = sellerProductService.updateProduct(
                extractSellerId(jwt),
                id,
                request.name(),
                request.description(),
                request.category(),
                request.price(),
                request.currency(),
                request.stockQuantity(),
                request.imageUrl()
        );
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ProductResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductStatusRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ProductSummary updated = sellerProductService.updateStatus(
                extractSellerId(jwt),
                id,
                request.status()
        );
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @PatchMapping("/{id}/stock")
    public ResponseEntity<ProductResponse> updateStock(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductStockRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ProductSummary updated = sellerProductService.updateStock(
                extractSellerId(jwt),
                id,
                request.stockQuantity()
        );
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archiveProduct(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        sellerProductService.archiveProduct(extractSellerId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static UUID extractSellerId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
