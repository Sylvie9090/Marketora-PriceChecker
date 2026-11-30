package com.example.pricechecker.product;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class SerpApiAmazonClient {
    private static final String API_BASE_URL = "https://serpapi.com";
    private static final String AMAZON_DOMAIN = "amazon.com";
    private final RestClient restClient;
    private final String apiKey;

    @Autowired
    public SerpApiAmazonClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.serpapi.api-key}") String apiKey
    ) {
        this(createRestClient(restClientBuilder), apiKey);
    }

    SerpApiAmazonClient(RestClient restClient, String apiKey) {
        this.restClient = restClient;
        this.apiKey = apiKey;
    }

    private static RestClient createRestClient(RestClient.Builder restClientBuilder) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        return restClientBuilder
                .requestFactory(requestFactory)
                .baseUrl(API_BASE_URL)
                .build();
    }

    public boolean isConfigured() {
        return StringUtils.hasText(apiKey);
    }

    public String marketplaceId() {
        return AMAZON_DOMAIN;
    }

    public List<ProductListing> search(String query, int limit) {
        JsonNode response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search.json")
                        .queryParam("engine", "amazon")
                        .queryParam("k", query)
                        .queryParam("amazon_domain", AMAZON_DOMAIN)
                        .queryParam("api_key", apiKey)
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
        if (response == null || response.has("error")) {
            throw new SerpApiException("SerpApi could not complete the Amazon product search.");
        }

        JsonNode results = response.path("organic_results");
        if (!results.isArray()) {
            throw new SerpApiException("SerpApi returned an invalid Amazon search response.");
        }

        Instant checkedAt = Instant.now();
        List<ProductListing> listings = new ArrayList<>();
        for (JsonNode item : results) {
            ProductListing listing = toListing(item, checkedAt);
            if (listing != null) {
                listings.add(listing);
                if (listings.size() >= limit) break;
            }
        }
        return listings;
    }

    private static ProductListing toListing(JsonNode item, Instant checkedAt) {
        String asin = text(item, "asin");
        String title = text(item, "title");
        String itemUrl = text(item, "link_clean");
        if (!StringUtils.hasText(itemUrl)) itemUrl = text(item, "link");
        JsonNode priceNode = item.path("price");
        BigDecimal price = decimalValue(item.path("extracted_price"));
        if (price == null) price = decimalValue(priceNode.path("value"));
        String currency = text(priceNode, "currency");
        if (!StringUtils.hasText(currency)) currency = "USD";
        if (!StringUtils.hasText(asin) || !StringUtils.hasText(title)
                || !StringUtils.hasText(itemUrl) || price == null
                || !StringUtils.hasText(currency)) {
            return null;
        }

        String imageUrl = text(item, "thumbnail");
        if (!StringUtils.hasText(imageUrl)) imageUrl = text(item, "image");
        String condition = text(item, "condition");
        return new ProductListing(
                "AMAZON:" + asin, title, price, currency, "AMAZON", itemUrl, imageUrl,
                condition, null, null, null, checkedAt);
    }

    private static String text(JsonNode object, String field) {
        JsonNode value = object.path(field);
        return value.isTextual() ? value.asText() : null;
    }

    private static BigDecimal decimalValue(JsonNode value) {
        if (value.isNumber()) return value.decimalValue();
        if (!value.isTextual()) return null;
        try {
            return new BigDecimal(value.asText());
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
