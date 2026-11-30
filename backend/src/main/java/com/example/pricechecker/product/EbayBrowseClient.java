package com.example.pricechecker.product;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Component
public class EbayBrowseClient {
    private static final String API_BASE_URL = "https://api.ebay.com";
    private static final String TOKEN_URL = "https://api.ebay.com/identity/v1/oauth2/token";
    private static final String OAUTH_SCOPE = "https://api.ebay.com/oauth/api_scope";
    private final RestClient restClient;
    private final String clientId;
    private final String clientSecret;
    private final String marketplaceId;
    private String cachedToken;
    private Instant tokenExpiresAt = Instant.EPOCH;

    public EbayBrowseClient(
            RestClient.Builder restClientBuilder,
            @Value("${app.ebay.client-id}") String clientId,
            @Value("${app.ebay.client-secret}") String clientSecret,
            @Value("${app.ebay.marketplace-id}") String marketplaceId
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = restClientBuilder
                .requestFactory(requestFactory)
                .baseUrl(API_BASE_URL)
                .build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.marketplaceId = marketplaceId;
    }

    public boolean isConfigured() {
        return StringUtils.hasText(clientId) && StringUtils.hasText(clientSecret);
    }

    public String marketplaceId() {
        return marketplaceId;
    }

    public List<ProductListing> search(String query, int limit) {
        String token = accessToken();
        JsonNode response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/buy/browse/v1/item_summary/search")
                        .queryParam("q", query)
                        .queryParam("limit", limit)
                        .build())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-EBAY-C-MARKETPLACE-ID", marketplaceId)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(JsonNode.class);
        if (response == null) {
            throw new EbayApiException("The eBay Browse API returned an invalid search response.");
        }
        JsonNode summaries = response.path("itemSummaries");
        if (!summaries.isArray()) {
            if (response.path("total").asLong(-1) == 0) return List.of();
            throw new EbayApiException("The eBay Browse API returned an invalid search response.");
        }

        Instant checkedAt = Instant.now();
        List<ProductListing> listings = new ArrayList<>();
        for (JsonNode item : summaries) {
            listings.add(toListing(item, checkedAt));
        }
        return listings;
    }

    private synchronized String accessToken() {
        if (cachedToken != null && Instant.now().isBefore(tokenExpiresAt.minusSeconds(60))) {
            return cachedToken;
        }
        String credentials = Base64.getEncoder().encodeToString(
                (clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
        String form = "grant_type=client_credentials&scope="
                + URLEncoder.encode(OAUTH_SCOPE, StandardCharsets.UTF_8);
        JsonNode tokenResponse = restClient.post()
                .uri(TOKEN_URL)
                .header(HttpHeaders.AUTHORIZATION, "Basic " + credentials)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
        if (tokenResponse == null || !StringUtils.hasText(tokenResponse.path("access_token").asText())
                || !tokenResponse.path("expires_in").canConvertToLong()) {
            throw new EbayApiException("The eBay OAuth service returned an invalid token response.");
        }
        cachedToken = tokenResponse.path("access_token").asText();
        tokenExpiresAt = Instant.now().plusSeconds(tokenResponse.path("expires_in").asLong());
        return cachedToken;
    }

    private static ProductListing toListing(JsonNode item, Instant checkedAt) {
        String itemId = requiredText(item, "itemId");
        String title = requiredText(item, "title");
        String itemUrl = requiredText(item, "itemWebUrl");
        JsonNode priceNode = item.path("price");
        BigDecimal price = decimalValue(priceNode, "value");
        String currency = requiredText(priceNode, "currency");

        JsonNode imageNode = item.path("image");
        String imageUrl = optionalText(imageNode, "imageUrl");
        String condition = optionalText(item, "condition");
        String seller = optionalText(item.path("seller"), "username");
        JsonNode shippingNode = item.path("shippingOptions").path(0).path("shippingCost");
        BigDecimal shippingPrice = decimalValueOrNull(shippingNode, "value");
        String shippingCurrency = optionalText(shippingNode, "currency");

        return new ProductListing(
                itemId, title, price, currency, "EBAY", itemUrl, imageUrl,
                condition, seller, shippingPrice, shippingCurrency, checkedAt);
    }

    private static String requiredText(JsonNode object, String field) {
        String value = optionalText(object, field);
        if (!StringUtils.hasText(value)) {
            throw new EbayApiException("The eBay Browse API omitted a required listing field.");
        }
        return value;
    }

    private static String optionalText(JsonNode object, String field) {
        JsonNode value = object.path(field);
        return value.isTextual() ? value.asText() : null;
    }

    private static BigDecimal decimalValue(JsonNode object, String field) {
        BigDecimal value = decimalValueOrNull(object, field);
        if (value == null) {
            throw new EbayApiException("The eBay Browse API returned an invalid listing price.");
        }
        return value;
    }

    private static BigDecimal decimalValueOrNull(JsonNode object, String field) {
        JsonNode value = object.path(field);
        if (value.isNumber()) return value.decimalValue();
        if (!value.isTextual()) return null;
        try {
            return new BigDecimal(value.asText());
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
