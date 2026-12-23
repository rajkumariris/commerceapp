package com.commerce.commerceapp.customer.internal.models;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "customer_orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerOrder {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private UUID id;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "customer_id", length = 36, nullable = false, updatable = false)
    private UUID customerId;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "address_id", length = 36, nullable = false, updatable = false)
    private UUID addressId;

    @Column(name = "status", length = 30, nullable = false)
    private String status;

    @Column(name = "total_amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "shipping_full_name", length = 150, nullable = false)
    private String shippingFullName;

    @Column(name = "shipping_line1", length = 255, nullable = false)
    private String shippingLine1;

    @Column(name = "shipping_city", length = 100, nullable = false)
    private String shippingCity;

    @Column(name = "shipping_state", length = 100, nullable = false)
    private String shippingState;

    @Column(name = "shipping_postal_code", length = 20, nullable = false)
    private String shippingPostalCode;

    @Column(name = "shipping_country_code", length = 2, nullable = false)
    private String shippingCountryCode;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public CustomerOrder(
            UUID id,
            UUID customerId,
            UUID addressId,
            String status,
            BigDecimal totalAmount,
            String currency,
            CustomerAddress shippingAddress
    ) {
        this.id = id;
        this.customerId = customerId;
        this.addressId = addressId;
        this.status = status;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.shippingFullName = shippingAddress.getFullName();
        this.shippingLine1 = shippingAddress.getLine1();
        this.shippingCity = shippingAddress.getCity();
        this.shippingState = shippingAddress.getState();
        this.shippingPostalCode = shippingAddress.getPostalCode();
        this.shippingCountryCode = shippingAddress.getCountryCode();
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        this.createdAt = Instant.now();
    }

    public void addItem(OrderItem item) {
        items.add(item);
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
