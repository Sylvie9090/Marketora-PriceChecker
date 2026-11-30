package com.example.pricechecker.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class RetailerDtos {
    private RetailerDtos() {
    }

    public record ShopRequest(
            @NotBlank @Size(max = 160) String shopName,
            @NotBlank @Size(max = 32) String phoneNumber,
            @NotBlank @Size(max = 240) String address,
            @NotBlank @Size(max = 100) String city
    ) {
    }

    public record PriceRequest(
            @NotBlank String productId,
            @NotNull @DecimalMin(value = "0.01") BigDecimal priceRwf,
            boolean inStock
    ) {
    }

    public record ShopResponse(
            String shopName, String phoneNumber, String address, String city, Instant updatedAt
    ) {
        static ShopResponse from(RetailerShop shop) {
            return new ShopResponse(shop.getShopName(), shop.getPhoneNumber(),
                    shop.getAddress(), shop.getCity(), shop.getUpdatedAt());
        }
    }

    public record PriceResponse(
            String id, String productId, String productName, String category,
            BigDecimal priceRwf, boolean inStock, String shopName, String phoneNumber,
            String address, String city, Instant updatedAt
    ) {
        static PriceResponse from(RetailerPrice price, RetailerShop shop) {
            CatalogProduct product = price.getProduct();
            return new PriceResponse(price.getId(), product.getId(), product.getName(),
                    product.getCategory().name(), price.getPriceRwf(), price.isInStock(),
                    shop.getShopName(), shop.getPhoneNumber(), shop.getAddress(),
                    shop.getCity(), price.getUpdatedAt());
        }
    }
}
