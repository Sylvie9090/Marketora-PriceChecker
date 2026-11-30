package com.example.pricechecker.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ProductDtos {
    private ProductDtos() {
    }

    public record Listing(
            String itemId,
            String title,
            BigDecimal price,
            String currency,
            BigDecimal shippingPrice,
            String shippingCurrency,
            String source,
            String itemUrl,
            String imageUrl,
            String condition,
            String seller,
            Instant lastCheckedAt
    ) {
        static Listing from(ProductListing listing) {
            return new Listing(
                    listing.getItemId(),
                    listing.getTitle(),
                    listing.getPrice(),
                    listing.getCurrency(),
                    listing.getShippingPrice(),
                    listing.getShippingCurrency(),
                    listing.getSource(),
                    listing.getItemUrl(),
                    listing.getImageUrl(),
                    listing.getConditionName(),
                    listing.getSellerName(),
                    listing.getLastCheckedAt());
        }
    }

    public record CatalogProductRequest(
            @NotBlank @Size(max = 180) String name,
            @NotNull CatalogCategory category,
            @NotBlank @Size(max = 100) String brand,
            @NotBlank @Size(max = 120) String model,
            @Size(max = 120) String variant,
            @Size(max = 64) String barcode,
            @Size(max = 2048) String imageUrl,
            @Size(max = 1000) String description
    ) {
    }

    public record CatalogProductResponse(
            String id,
            String name,
            CatalogCategory category,
            String brand,
            String model,
            String variant,
            String barcode,
            String imageUrl,
            String description,
            boolean enabled,
            Instant createdAt
    ) {
        static CatalogProductResponse from(CatalogProduct product) {
            return new CatalogProductResponse(
                    product.getId(), product.getName(), product.getCategory(), product.getBrand(),
                    product.getModel(), product.getVariant(), product.getBarcode(),
                    product.getImageUrl(), product.getDescription(), product.isEnabled(),
                    product.getCreatedAt());
        }
    }

    public record SearchResponse(
            List<Listing> products,
            String source,
            String status,
            String marketplaceId,
            Instant checkedAt,
            String message
    ) {
    }
}
