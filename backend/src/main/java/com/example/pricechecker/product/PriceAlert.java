package com.example.pricechecker.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "price_alerts", uniqueConstraints =
        @UniqueConstraint(name = "uk_price_alerts_account_item", columnNames = {"account_email", "product_item_id"}))
public class PriceAlert {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "account_email", length = 254, nullable = false)
    private String accountEmail;

    @Column(name = "product_item_id", length = 128, nullable = false)
    private String productItemId;

    @Column(name = "target_price_rwf", nullable = false, precision = 19, scale = 2)
    private BigDecimal targetPriceRwf;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PriceAlert() {
    }

    public PriceAlert(String accountEmail, String productItemId, BigDecimal targetPriceRwf) {
        this.id = UUID.randomUUID().toString();
        this.accountEmail = accountEmail;
        this.productItemId = productItemId;
        this.targetPriceRwf = targetPriceRwf;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public String getProductItemId() {
        return productItemId;
    }

    public BigDecimal getTargetPriceRwf() {
        return targetPriceRwf;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateTarget(BigDecimal targetPriceRwf) {
        this.targetPriceRwf = targetPriceRwf;
        this.updatedAt = Instant.now();
    }
}
