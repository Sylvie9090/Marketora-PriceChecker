package com.example.pricechecker.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.example.pricechecker.product.RetailerDtos.*;

@RestController
@Validated
public class RetailerController {
    private final RetailerService retailerService;

    public RetailerController(RetailerService retailerService) {
        this.retailerService = retailerService;
    }

    @GetMapping("/api/retailer/shop")
    public ShopResponse shop(@AuthenticationPrincipal String email) {
        return retailerService.shop(email);
    }

    @PutMapping("/api/retailer/shop")
    public ShopResponse saveShop(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody ShopRequest request
    ) {
        return retailerService.saveShop(email, request);
    }

    @GetMapping("/api/retailer/prices")
    public List<PriceResponse> myPrices(@AuthenticationPrincipal String email) {
        return retailerService.myPrices(email);
    }

    @PostMapping("/api/retailer/prices")
    @ResponseStatus(HttpStatus.CREATED)
    public PriceResponse createPrice(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody PriceRequest request
    ) {
        return retailerService.savePrice(email, null, request);
    }

    @PutMapping("/api/retailer/prices/{id}")
    public PriceResponse updatePrice(
            @AuthenticationPrincipal String email,
            @PathVariable @Size(max = 36) String id,
            @Valid @RequestBody PriceRequest request
    ) {
        return retailerService.savePrice(email, id, request);
    }

    @DeleteMapping("/api/retailer/prices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePrice(
            @AuthenticationPrincipal String email,
            @PathVariable @Size(max = 36) String id
    ) {
        retailerService.deletePrice(email, id);
    }

    @GetMapping("/api/shops/prices")
    public List<PriceResponse> publicPrices(
            @RequestParam(required = false, defaultValue = "") @Size(max = 200) String q,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit
    ) {
        return retailerService.publicPrices(q, limit);
    }
}
