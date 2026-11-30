package com.example.pricechecker.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public final class UserProductDtos {
    private UserProductDtos() {
    }

    public record SavedProductRequest(
            @NotBlank @Size(max = 128) String itemId
    ) {
    }

    public record PriceAlertRequest(
            @NotBlank @Size(max = 128) String itemId,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2)
            BigDecimal targetPriceRwf
    ) {
    }

    public record SavedProductResponse(
            ProductDtos.Listing listing,
            Instant savedAt
    ) {
    }

    public record PriceAlertResponse(
            ProductDtos.Listing listing,
            BigDecimal targetPriceRwf,
            Instant updatedAt
    ) {
    }
}
