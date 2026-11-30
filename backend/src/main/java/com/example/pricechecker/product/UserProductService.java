package com.example.pricechecker.product;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

import static com.example.pricechecker.product.UserProductDtos.*;

@Service
public class UserProductService {
    private final SavedProductRepository savedProducts;
    private final PriceAlertRepository priceAlerts;
    private final ProductListingRepository productListings;

    public UserProductService(
            SavedProductRepository savedProducts,
            PriceAlertRepository priceAlerts,
            ProductListingRepository productListings
    ) {
        this.savedProducts = savedProducts;
        this.priceAlerts = priceAlerts;
        this.productListings = productListings;
    }

    @Transactional(readOnly = true)
    public List<SavedProductResponse> savedProducts(String email) {
        return savedProducts.findAllByAccountEmailOrderBySavedAtDesc(normalizeEmail(email)).stream()
                .map(saved -> new SavedProductResponse(
                        ProductDtos.Listing.from(findListing(saved.getProductItemId())), saved.getSavedAt()))
                .toList();
    }

    @Transactional
    public SavedProductResponse saveProduct(String email, String itemId) {
        String accountEmail = normalizeEmail(email);
        ProductListing listing = findListing(itemId);
        SavedProduct saved = savedProducts.findByAccountEmailAndProductItemId(accountEmail, itemId)
                .orElseGet(() -> savedProducts.save(new SavedProduct(accountEmail, itemId)));
        return new SavedProductResponse(ProductDtos.Listing.from(listing), saved.getSavedAt());
    }

    @Transactional
    public void removeSavedProduct(String email, String itemId) {
        savedProducts.deleteByAccountEmailAndProductItemId(normalizeEmail(email), itemId);
    }

    @Transactional(readOnly = true)
    public List<PriceAlertResponse> priceAlerts(String email) {
        return priceAlerts.findAllByAccountEmailOrderByUpdatedAtDesc(normalizeEmail(email)).stream()
                .map(alert -> new PriceAlertResponse(
                        ProductDtos.Listing.from(findListing(alert.getProductItemId())),
                        alert.getTargetPriceRwf(),
                        alert.getUpdatedAt()))
                .toList();
    }

    @Transactional
    public PriceAlertResponse savePriceAlert(String email, PriceAlertRequest request) {
        String accountEmail = normalizeEmail(email);
        ProductListing listing = findListing(request.itemId());
        PriceAlert alert = priceAlerts.findByAccountEmailAndProductItemId(accountEmail, request.itemId())
                .map(existing -> {
                    existing.updateTarget(request.targetPriceRwf());
                    return existing;
                })
                .orElseGet(() -> priceAlerts.save(
                        new PriceAlert(accountEmail, request.itemId(), request.targetPriceRwf())));
        return new PriceAlertResponse(
                ProductDtos.Listing.from(listing), alert.getTargetPriceRwf(), alert.getUpdatedAt());
    }

    @Transactional
    public void removePriceAlert(String email, String itemId) {
        priceAlerts.deleteByAccountEmailAndProductItemId(normalizeEmail(email), itemId);
    }

    private ProductListing findListing(String itemId) {
        return productListings.findById(itemId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Search for this live listing again before saving it."));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
