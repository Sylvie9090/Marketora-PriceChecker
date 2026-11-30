package com.example.pricechecker.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "retailer_prices")
public class RetailerPrice {
    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "account_email", length = 254, nullable = false)
    private String accountEmail;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "catalog_product_id", nullable = false)
    private CatalogProduct product;

    @Column(name = "price_rwf", precision = 19, scale = 2, nullable = false)
    private BigDecimal priceRwf;

    @Column(name = "in_stock", nullable = false)
    private boolean inStock;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RetailerPrice() {
    }

    public RetailerPrice(String accountEmail, CatalogProduct product, BigDecimal priceRwf, boolean inStock) {
        this.id = UUID.randomUUID().toString();
        this.accountEmail = accountEmail;
        this.product = product;
        update(priceRwf, inStock);
    }

    public void update(BigDecimal priceRwf, boolean inStock) {
        this.priceRwf = priceRwf;
        this.inStock = inStock;
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getAccountEmail() { return accountEmail; }
    public CatalogProduct getProduct() { return product; }
    public BigDecimal getPriceRwf() { return priceRwf; }
    public boolean isInStock() { return inStock; }
    public Instant getUpdatedAt() { return updatedAt; }
}
