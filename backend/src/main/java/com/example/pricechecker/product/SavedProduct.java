package com.example.pricechecker.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "saved_products", uniqueConstraints =
        @UniqueConstraint(name = "uk_saved_products_account_item", columnNames = {"account_email", "product_item_id"}))
public class SavedProduct {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "account_email", length = 254, nullable = false)
    private String accountEmail;

    @Column(name = "product_item_id", length = 128, nullable = false)
    private String productItemId;

    @Column(name = "saved_at", nullable = false)
    private Instant savedAt;

    protected SavedProduct() {
    }

    public SavedProduct(String accountEmail, String productItemId) {
        this.id = UUID.randomUUID().toString();
        this.accountEmail = accountEmail;
        this.productItemId = productItemId;
        this.savedAt = Instant.now();
    }

    public String getProductItemId() {
        return productItemId;
    }

    public Instant getSavedAt() {
        return savedAt;
    }
}
