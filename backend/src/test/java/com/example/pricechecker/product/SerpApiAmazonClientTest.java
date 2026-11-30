package com.example.pricechecker.product;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SerpApiAmazonClientTest {
    @Test
    void callsAmazonSearchAndMapsPricedProducts() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        server.expect(requestTo(
                        "https://serpapi.com/search.json?engine=amazon&k=iphone"
                                + "&amazon_domain=amazon.com&api_key=test-key"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {
                          "organic_results": [
                            {
                              "asin": "B0PHONE",
                              "title": "Example phone",
                              "link": "https://www.amazon.com/sponsored/B0PHONE",
                              "link_clean": "https://www.amazon.com/dp/B0PHONE",
                              "thumbnail": "https://images.example/phone.jpg",
                              "price": "$799.99",
                              "extracted_price": 799.99
                            },
                            {"asin": "B0NO_PRICE", "title": "Unpriced result"}
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        SerpApiAmazonClient client = new SerpApiAmazonClient(
                restClientBuilder.baseUrl("https://serpapi.com").build(), "test-key");

        var products = client.search("iphone", 10);

        assertEquals(1, products.size());
        assertEquals("AMAZON:B0PHONE", products.get(0).getItemId());
        assertEquals("AMAZON", products.get(0).getSource());
        assertEquals("https://www.amazon.com/dp/B0PHONE", products.get(0).getItemUrl());
        assertEquals(new BigDecimal("799.99"), products.get(0).getPrice());
        assertEquals("USD", products.get(0).getCurrency());
        assertNotNull(products.get(0).getLastCheckedAt());
        server.verify();
    }
}
