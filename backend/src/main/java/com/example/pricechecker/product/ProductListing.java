package com.example.pricechecker.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "product_listings")
public class ProductListing {
    @Id
    @Column(name = "item_id", length = 128, nullable = false)
    private String itemId;

    @Column(length = 512, nullable = false)
    private String title;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal price;

    @Column(length = 3, nullable = false)
    private String currency;

    @Column(length = 32, nullable = false)
    private String source;

    @Column(name = "item_url", length = 2048, nullable = false)
    private String itemUrl;

    @Column(name = "image_url", length = 2048)
    private String imageUrl;

    @Column(name = "condition_name", length = 128)
    private String conditionName;

    @Column(name = "seller_name", length = 255)
    private String sellerName;

    @Column(name = "shipping_price", precision = 19, scale = 4)
    private BigDecimal shippingPrice;

    @Column(name = "shipping_currency", length = 3)
    private String shippingCurrency;

    @Column(name = "last_checked_at", nullable = false)
    private Instant lastCheckedAt;

    protected ProductListing() {
    }

    public ProductListing(
            String itemId,
            String title,
            BigDecimal price,
            String currency,
            String source,
            String itemUrl,
            String imageUrl,
            String conditionName,
            String sellerName,
            BigDecimal shippingPrice,
            String shippingCurrency,
            Instant lastCheckedAt
    ) {
        this.itemId = itemId;
        this.title = title;
        this.price = price;
        this.currency = currency;
        this.source = source;
        this.itemUrl = itemUrl;
        this.imageUrl = imageUrl;
        this.conditionName = conditionName;
        this.sellerName = sellerName;
        this.shippingPrice = shippingPrice;
        this.shippingCurrency = shippingCurrency;
        this.lastCheckedAt = lastCheckedAt;
    }

    public String getItemId() {
        return itemId;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getCurrency() {
        return currency;
    }

    public String getSource() {
        return source;
    }

    public String getItemUrl() {
        return itemUrl;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getConditionName() {
        return conditionName;
    }

    public String getSellerName() {
        return sellerName;
    }

    public BigDecimal getShippingPrice() {
        return shippingPrice;
    }

    public String getShippingCurrency() {
        return shippingCurrency;
    }

    public Instant getLastCheckedAt() {
        return lastCheckedAt;
    }
}
