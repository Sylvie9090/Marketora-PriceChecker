package com.example.pricechecker.product;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductSearchServiceTest {
    @Mock
    private SerpApiAmazonClient serpApiAmazonClient;

    @Mock
    private EbayBrowseClient ebayBrowseClient;

    @Mock
    private ProductListingRepository listings;

    @Mock
    private SearchActivityRepository searchActivities;

    @InjectMocks
    private ProductSearchService productSearchService;

    @Test
    void searchesAmazonAndPersistsLiveListingsWhenSerpApiIsConfigured() {
        ProductListing product = new ProductListing(
                "AMAZON:B0PHONE", "Example phone", new BigDecimal("799.99"), "USD",
                "AMAZON", "https://amazon.com/dp/B0PHONE", null, null, null, null, null, Instant.now());
        when(serpApiAmazonClient.isConfigured()).thenReturn(true);
        when(serpApiAmazonClient.marketplaceId()).thenReturn("amazon.com");
        when(serpApiAmazonClient.search("phone", 20)).thenReturn(List.of(product));

        ProductDtos.SearchResponse result = productSearchService.search(" phone ", 20);

        assertEquals("LIVE", result.status());
        assertEquals("AMAZON", result.source());
        assertEquals("amazon.com", result.marketplaceId());
        assertEquals(1, result.products().size());
        assertEquals("AMAZON:B0PHONE", result.products().get(0).itemId());
        verify(listings).saveAll(List.of(product));
        verify(ebayBrowseClient, never()).search("phone", 20);
    }

    @Test
    void fallsBackToEbayWhenSerpApiIsNotConfigured() {
        when(serpApiAmazonClient.isConfigured()).thenReturn(false);
        when(ebayBrowseClient.isConfigured()).thenReturn(true);
        when(ebayBrowseClient.marketplaceId()).thenReturn("EBAY_US");
        when(ebayBrowseClient.search("phone", 20)).thenReturn(List.of());

        ProductDtos.SearchResponse result = productSearchService.search("phone", 20);

        assertEquals("LIVE", result.status());
        assertEquals("EBAY", result.source());
        assertEquals("EBAY_US", result.marketplaceId());
        verify(serpApiAmazonClient, never()).search("phone", 20);
        verify(listings).saveAll(List.of());
    }

    @Test
    void reportsUnavailableWithoutInventingListingsWhenNoProviderIsConfigured() {
        when(serpApiAmazonClient.isConfigured()).thenReturn(false);
        when(serpApiAmazonClient.marketplaceId()).thenReturn("amazon.com");
        when(ebayBrowseClient.isConfigured()).thenReturn(false);

        ProductDtos.SearchResponse result = productSearchService.search("phone", 20);

        assertEquals("NOT_CONFIGURED", result.status());
        assertEquals("AMAZON", result.source());
        assertTrue(result.products().isEmpty());
        assertEquals("amazon.com", result.marketplaceId());
        verify(serpApiAmazonClient, never()).search("phone", 20);
        verify(ebayBrowseClient, never()).search("phone", 20);
        verify(listings, never()).saveAll(org.mockito.ArgumentMatchers.anyList());
    }
}
