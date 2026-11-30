package com.example.pricechecker.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.example.pricechecker.product.UserProductDtos.*;

@RestController
@Validated
@RequestMapping("/api/me")
public class UserProductController {
    private final UserProductService userProductService;

    public UserProductController(UserProductService userProductService) {
        this.userProductService = userProductService;
    }

    @GetMapping("/saved-products")
    public List<SavedProductResponse> savedProducts(@AuthenticationPrincipal String email) {
        return userProductService.savedProducts(email);
    }

    @PostMapping("/saved-products")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedProductResponse saveProduct(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody SavedProductRequest request
    ) {
        return userProductService.saveProduct(email, request.itemId());
    }

    @DeleteMapping("/saved-products/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSavedProduct(
            @AuthenticationPrincipal String email,
            @PathVariable @Size(max = 128) String itemId
    ) {
        userProductService.removeSavedProduct(email, itemId);
    }

    @GetMapping("/price-alerts")
    public List<PriceAlertResponse> priceAlerts(@AuthenticationPrincipal String email) {
        return userProductService.priceAlerts(email);
    }

    @PutMapping("/price-alerts")
    public PriceAlertResponse savePriceAlert(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody PriceAlertRequest request
    ) {
        return userProductService.savePriceAlert(email, request);
    }

    @DeleteMapping("/price-alerts/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePriceAlert(
            @AuthenticationPrincipal String email,
            @PathVariable @Size(max = 128) String itemId
    ) {
        userProductService.removePriceAlert(email, itemId);
    }
}
