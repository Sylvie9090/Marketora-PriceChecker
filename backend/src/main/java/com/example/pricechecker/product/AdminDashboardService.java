package com.example.pricechecker.product;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class AdminDashboardService {
    private final SearchActivityRepository searches;
    private final SavedProductRepository savedProducts;
    private final PriceAlertRepository priceAlerts;
    private final ProductListingRepository listings;
    private final SerpApiAmazonClient amazon;
    private final EbayBrowseClient ebay;

    public AdminDashboardService(
            SearchActivityRepository searches,
            SavedProductRepository savedProducts,
            PriceAlertRepository priceAlerts,
            ProductListingRepository listings,
            SerpApiAmazonClient amazon,
            EbayBrowseClient ebay
    ) {
        this.searches = searches;
        this.savedProducts = savedProducts;
        this.priceAlerts = priceAlerts;
        this.listings = listings;
        this.amazon = amazon;
        this.ebay = ebay;
    }

    @Transactional(readOnly = true)
    public DashboardStats stats() {
        Instant startOfDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        String feedStatus = amazon.isConfigured() ? "AMAZON"
                : ebay.isConfigured() ? "EBAY" : "NOT_CONFIGURED";
        Instant lastSuccessfulSearch = listings.findTopByOrderByLastCheckedAtDesc()
                .map(ProductListing::getLastCheckedAt)
                .orElse(null);
        return new DashboardStats(
                searches.countByRecordedAtGreaterThanEqual(startOfDay),
                savedProducts.count(),
                priceAlerts.count(),
                searches.countBySerpApiCallTrue(),
                lastSuccessfulSearch,
                feedStatus);
    }

    public record DashboardStats(
            long searchesToday,
            long savedProducts,
            long alertsSet,
            long serpApiCalls,
            Instant lastSuccessfulSearchAt,
            String feedStatus
    ) {
    }
}
