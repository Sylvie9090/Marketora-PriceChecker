package com.example.pricechecker.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "catalog_products")
public class CatalogProduct {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(length = 180, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 24, nullable = false)
    private CatalogCategory category;

    @Column(length = 100, nullable = false)
    private String brand;

    @Column(length = 120, nullable = false)
    private String model;

    @Column(length = 120)
    private String variant;

    @Column(length = 64)
    private String barcode;

    @Column(name = "image_url", length = 2048)
    private String imageUrl;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CatalogProduct() {
    }

    public CatalogProduct(
            String name,
            CatalogCategory category,
            String brand,
            String model,
            String variant,
            String barcode,
            String imageUrl,
            String description
    ) {
        this.id = UUID.randomUUID().toString();
        this.name = name.trim();
        this.category = category;
        this.brand = brand.trim();
        this.model = model.trim();
        this.variant = clean(variant);
        this.barcode = clean(barcode);
        this.imageUrl = clean(imageUrl);
        this.description = clean(description);
        this.enabled = true;
        this.createdAt = Instant.now();
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public CatalogCategory getCategory() {
        return category;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getVariant() {
        return variant;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void update(
            String name,
            CatalogCategory category,
            String brand,
            String model,
            String variant,
            String barcode,
            String imageUrl,
            String description
    ) {
        this.name = name.trim();
        this.category = category;
        this.brand = brand.trim();
        this.model = model.trim();
        this.variant = clean(variant);
        this.barcode = clean(barcode);
        this.imageUrl = clean(imageUrl);
        this.description = clean(description);
    }
}
