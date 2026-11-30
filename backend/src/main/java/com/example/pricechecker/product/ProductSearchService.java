package com.example.pricechecker.product;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

import static com.example.pricechecker.product.ProductDtos.*;

@Service
public class ProductSearchService {
    private final SerpApiAmazonClient serpApiAmazonClient;
    private final EbayBrowseClient ebayBrowseClient;
    private final ProductListingRepository listings;
    private final SearchActivityRepository searchActivities;

    public ProductSearchService(
            SerpApiAmazonClient serpApiAmazonClient,
            EbayBrowseClient ebayBrowseClient,
            ProductListingRepository listings,
            SearchActivityRepository searchActivities
    ) {
        this.serpApiAmazonClient = serpApiAmazonClient;
        this.ebayBrowseClient = ebayBrowseClient;
        this.listings = listings;
        this.searchActivities = searchActivities;
    }

    public SearchResponse search(String query, int limit) {
        if (serpApiAmazonClient.isConfigured()) {
            searchActivities.save(new SearchActivity(true));
            List<ProductListing> liveListings = serpApiAmazonClient.search(query.trim(), limit);
            listings.saveAll(liveListings);
            return new SearchResponse(
                    liveListings.stream().map(Listing::from).toList(),
                    "AMAZON",
                    "LIVE",
                    serpApiAmazonClient.marketplaceId(),
                    Instant.now(),
                    null);
        }
        if (!ebayBrowseClient.isConfigured()) {
            searchActivities.save(new SearchActivity(false));
            return new SearchResponse(
                    List.of(), "AMAZON", "NOT_CONFIGURED", serpApiAmazonClient.marketplaceId(),
                    null, "Live Amazon listings are unavailable until SERPAPI_API_KEY is configured.");
        }
        searchActivities.save(new SearchActivity(false));
        List<ProductListing> liveListings = ebayBrowseClient.search(query.trim(), limit);
        listings.saveAll(liveListings);
        return new SearchResponse(
                liveListings.stream().map(Listing::from).toList(),
                "EBAY",
                "LIVE",
                ebayBrowseClient.marketplaceId(),
                Instant.now(),
                null);
    }
}
