package com.commerce.commerceapp.seller.internal.services;

import com.commerce.commerceapp.identity.IdentityQueryApi;
import com.commerce.commerceapp.identity.RoleName;
import com.commerce.commerceapp.identity.UserSummary;
import com.commerce.commerceapp.seller.ProductListedEvent;
import com.commerce.commerceapp.seller.ProductStatus;
import com.commerce.commerceapp.seller.ProductSummary;
import com.commerce.commerceapp.seller.ProductUpdatedEvent;
import com.commerce.commerceapp.seller.internal.models.Product;
import com.commerce.commerceapp.seller.internal.repositories.ProductRepository;
import com.commerce.commerceapp.shared.exception.ConflictException;
import com.commerce.commerceapp.shared.exception.ForbiddenException;
import com.commerce.commerceapp.shared.exception.ResourceNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class SellerProductService {

    private final ProductRepository productRepository;
    private final IdentityQueryApi identityQueryApi;
    private final ApplicationEventPublisher eventPublisher;

    public SellerProductService(
            ProductRepository productRepository,
            IdentityQueryApi identityQueryApi,
            ApplicationEventPublisher eventPublisher
    ) {
        this.productRepository = productRepository;
        this.identityQueryApi = identityQueryApi;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ProductSummary createProduct(
            UUID sellerId,
            String sku,
            String name,
            String description,
            String category,
            BigDecimal price,
            String currency,
            int stockQuantity,
            String imageUrl,
            ProductStatus initialStatus
    ) {
        verifyActiveSeller(sellerId);

        String normalizedSku = Product.normalizeSku(sku);
        if (productRepository.existsBySellerIdAndSku(sellerId, normalizedSku)) {
            throw new ConflictException("DUPLICATE_SKU", "A product with SKU '" + normalizedSku + "' already exists for this seller");
        }

        ProductStatus status = initialStatus == null ? ProductStatus.DRAFT : initialStatus;
        if (status == ProductStatus.ARCHIVED) {
            status = ProductStatus.DRAFT;
        }

        Product product = new Product(
                UUID.randomUUID(),
                sellerId,
                normalizedSku,
                name,
                description,
                category,
                price,
                currency,
                stockQuantity,
                imageUrl,
                status
        );
        Product saved = productRepository.save(product);

        eventPublisher.publishEvent(new ProductListedEvent(
                saved.getId(),
                saved.getSellerId(),
                saved.getSku(),
                saved.getName(),
                saved.getPrice(),
                saved.getCurrency(),
                saved.getStockQuantity(),
                saved.getStatus(),
                Instant.now()
        ));

        return toSummary(saved);
    }

    @Transactional(readOnly = true)
    public Page<ProductSummary> listSellerProducts(
            UUID sellerId,
            ProductStatus status,
            String category,
            Pageable pageable
    ) {
        boolean hasCategory = category != null && !category.isBlank();
        Page<Product> page;

        if (status != null && hasCategory) {
            page = productRepository.findBySellerIdAndStatusAndCategoryIgnoreCase(
                    sellerId, status, category.trim(), pageable
            );
        } else if (status != null) {
            page = productRepository.findBySellerIdAndStatus(sellerId, status, pageable);
        } else if (hasCategory) {
            page = productRepository.findBySellerIdAndCategoryIgnoreCase(sellerId, category.trim(), pageable);
        } else {
            page = productRepository.findBySellerId(sellerId, pageable);
        }

        return page.map(SellerProductService::toSummary);
    }

    @Transactional(readOnly = true)
    public ProductSummary getSellerProduct(UUID sellerId, UUID productId) {
        return toSummary(findOwnedOrThrow(sellerId, productId));
    }

    @Transactional
    public ProductSummary updateProduct(
            UUID sellerId,
            UUID productId,
            String name,
            String description,
            String category,
            BigDecimal price,
            String currency,
            int stockQuantity,
            String imageUrl
    ) {
        verifyActiveSeller(sellerId);

        Product product = findOwnedOrThrow(sellerId, productId);
        product.updateDetails(name, description, category, price, currency, stockQuantity, imageUrl);
        Product saved = productRepository.save(product);
        publishUpdated(saved);
        return toSummary(saved);
    }

    @Transactional
    public ProductSummary updateStatus(UUID sellerId, UUID productId, ProductStatus newStatus) {
        verifyActiveSeller(sellerId);

        Product product = findOwnedOrThrow(sellerId, productId);
        product.changeStatus(newStatus);
        Product saved = productRepository.save(product);
        publishUpdated(saved);
        return toSummary(saved);
    }

    @Transactional
    public ProductSummary updateStock(UUID sellerId, UUID productId, int stockQuantity) {
        verifyActiveSeller(sellerId);

        Product product = findOwnedOrThrow(sellerId, productId);
        product.updateStock(stockQuantity);
        Product saved = productRepository.save(product);
        publishUpdated(saved);
        return toSummary(saved);
    }

    @Transactional
    public void archiveProduct(UUID sellerId, UUID productId) {
        verifyActiveSeller(sellerId);

        Product product = findOwnedOrThrow(sellerId, productId);
        if (product.getStatus() != ProductStatus.ARCHIVED) {
            product.changeStatus(ProductStatus.ARCHIVED);
            Product saved = productRepository.save(product);
            publishUpdated(saved);
        }
    }

    private void verifyActiveSeller(UUID sellerId) {
        UserSummary user = identityQueryApi.findById(sellerId)
                .orElseThrow(() -> new ForbiddenException("SELLER_NOT_FOUND", "Seller account does not exist"));

        if (!user.enabled()) {
            throw new ForbiddenException("ACCOUNT_DISABLED", "Seller account is disabled");
        }
        if (!user.roles().contains(RoleName.SELLER)) {
            throw new ForbiddenException("NOT_A_SELLER", "User does not have the SELLER role");
        }
    }

    private Product findOwnedOrThrow(UUID sellerId, UUID productId) {
        return productRepository.findByIdAndSellerId(productId, sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("PRODUCT_NOT_FOUND", "Product not found"));
    }

    private void publishUpdated(Product product) {
        eventPublisher.publishEvent(new ProductUpdatedEvent(
                product.getId(),
                product.getSellerId(),
                product.getName(),
                product.getPrice(),
                product.getCurrency(),
                product.getStockQuantity(),
                product.getStatus(),
                Instant.now()
        ));
    }

    static ProductSummary toSummary(Product product) {
        return new ProductSummary(
                product.getId(),
                product.getSellerId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getCategory(),
                product.getPrice(),
                product.getCurrency(),
                product.getStockQuantity(),
                product.getImageUrl(),
                product.getStatus(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
