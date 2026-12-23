package com.commerce.commerceapp.customer.internal.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "customer_order_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

    @Id
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private CustomerOrder order;

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "product_id", length = 36, nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "sku", length = 64, nullable = false)
    private String sku;

    @Column(name = "product_name", length = 200, nullable = false)
    private String productName;

    @Column(name = "unit_price", precision = 14, scale = 2, nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "line_total", precision = 14, scale = 2, nullable = false)
    private BigDecimal lineTotal;

    public OrderItem(
            UUID id,
            CustomerOrder order,
            UUID productId,
            String sku,
            String productName,
            BigDecimal unitPrice,
            String currency,
            int quantity,
            BigDecimal lineTotal
    ) {
        this.id = id;
        this.order = order;
        this.productId = productId;
        this.sku = sku;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.currency = currency;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
    }
}
