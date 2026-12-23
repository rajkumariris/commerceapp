package com.commerce.commerceapp.seller.internal.models;

import com.commerce.commerceapp.seller.ProductStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "seller_products", uniqueConstraints = @UniqueConstraint(name = "uk_seller_products_seller_sku", columnNames = {
        "seller_id", "sku" }))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private UUID id;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "seller_id", length = 36, nullable = false, updatable = false)
    private UUID sellerId;

    @Column(name = "sku", length = 64, nullable = false, updatable = false)
    private String sku;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "category", length = 100, nullable = false)
    private String category;

    @Column(name = "price", precision = 14, scale = 2, nullable = false)
    private BigDecimal price;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ProductStatus status;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Product(
            UUID id,
            UUID sellerId,
            String sku,
            String name,
            String description,
            String category,
            BigDecimal price,
            String currency,
            int stockQuantity,
            String imageUrl,
            ProductStatus status) {
        this.id = id;
        this.sellerId = sellerId;
        this.sku = normalizeSku(sku);
        this.name = name.trim();
        this.description = normalizeOptional(description);
        this.category = category.trim();
        this.price = normalizePrice(price);
        this.currency = normalizeCurrency(currency);
        this.stockQuantity = stockQuantity;
        this.imageUrl = normalizeOptional(imageUrl);
        this.status = status == null ? ProductStatus.DRAFT : status;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public static String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }

    public static String normalizeCurrency(String currency) {
        return currency.trim().toUpperCase(Locale.ROOT);
    }

    private static BigDecimal normalizePrice(BigDecimal price) {
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public void updateDetails(
            String name,
            String description,
            String category,
            BigDecimal price,
            String currency,
            int stockQuantity,
            String imageUrl) {
        this.name = name.trim();
        this.description = normalizeOptional(description);
        this.category = category.trim();
        this.price = normalizePrice(price);
        this.currency = normalizeCurrency(currency);
        this.stockQuantity = stockQuantity;
        this.imageUrl = normalizeOptional(imageUrl);
    }

    public void changeStatus(ProductStatus status) {
        this.status = status;
    }

    public void updateStock(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public void updateImageUrl(String imageUrl) {
        this.imageUrl = normalizeOptional(imageUrl);
    }
}
