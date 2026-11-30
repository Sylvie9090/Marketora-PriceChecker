package com.example.pricechecker;

import com.example.pricechecker.product.ProductListing;
import com.example.pricechecker.product.ProductListingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:pricechecker;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.security.jwt-secret=integration-test-jwt-signing-secret-at-least-32-bytes",
        "app.bootstrap-admin.email=admin@example.com",
        "app.bootstrap-admin.password=StrongAdminPass1!",
        "app.serpapi.api-key="
})
@AutoConfigureMockMvc
class BackendApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductListingRepository productListings;

    @Test
    void registersUsersEnforcesRolesAndReportsUnavailableLiveFeed() throws Exception {
        String shopperToken = register("shopper@example.com", "0781234567", "SHOPPER");
        productListings.saveAndFlush(new ProductListing(
                "AMAZON:B0TEST", "Test phone", new java.math.BigDecimal("699.99"), "USD",
                "AMAZON", "https://www.amazon.com/dp/B0TEST", null, "New", null,
                null, null, java.time.Instant.now()));
        mockMvc.perform(get("/api/me")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SHOPPER"))
                .andExpect(jsonPath("$.phoneNumber").value("0781234567"));
        mockMvc.perform(get("/api/me/saved-products"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/me/saved-products")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":"AMAZON:B0TEST"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.listing.title").value("Test phone"));
        mockMvc.perform(post("/api/me/saved-products")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":"AMAZON:B0TEST"}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/me/saved-products")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(put("/api/me/price-alerts")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":"AMAZON:B0TEST","targetPriceRwf":800000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetPriceRwf").value(800000));
        mockMvc.perform(put("/api/me/price-alerts")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"itemId":"AMAZON:B0TEST","targetPriceRwf":750000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetPriceRwf").value(750000));
        mockMvc.perform(get("/api/me/price-alerts")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].targetPriceRwf").value(750000));
        mockMvc.perform(delete("/api/me/price-alerts/AMAZON:B0TEST")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/me/saved-products/AMAZON:B0TEST")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/catalog/products")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Unauthorized phone","category":"PHONE","brand":"Example",
                                 "model":"X1"}
                                """))
                .andExpect(status().isForbidden());

        String retailerToken = register("retailer@example.com", null, "RETAILER");
        mockMvc.perform(get("/api/me/saved-products")
                        .header("Authorization", "Bearer " + retailerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"retailer@example.com","password":"WrongPassword1!"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/me")
                        .header("Authorization", "Bearer " + retailerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("RETAILER"));

        String adminToken = login("admin@example.com", "StrongAdminPass1!");
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        mockMvc.perform(patch("/api/admin/users/retailer@example.com/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"SHOPPER"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SHOPPER"));
        mockMvc.perform(patch("/api/admin/users/admin@example.com/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"RETAILER"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("last active administrator")));
        mockMvc.perform(patch("/api/admin/users/admin@example.com/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUSPENDED"}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/admin/users/admin@example.com")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/admin/users/retailer@example.com/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"SUSPENDED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"retailer@example.com","password":"StrongPass1!"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/me")
                        .header("Authorization", "Bearer " + retailerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/admin/users/retailer@example.com/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"ACTIVE"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/admin/users/retailer@example.com/password")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"newPassword":"ResetPassword2!"}
                                """))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"retailer@example.com","password":"ResetPassword2!"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/catalog/products").param("q", "phones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        String catalogResponse = mockMvc.perform(post("/api/admin/catalog/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Example Galaxy Phone","category":"PHONE","brand":"Example",
                                 "model":"Galaxy X1","variant":"128GB","barcode":"1234567890123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("PHONE"))
                .andExpect(jsonPath("$.name").value("Example Galaxy Phone"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String catalogProductId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(catalogResponse).path("id").asText();
        mockMvc.perform(post("/api/admin/catalog/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Duplicate barcode","category":"PHONE","brand":"Example",
                                 "model":"Galaxy X2","barcode":"1234567890123"}
                                """))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/catalog/products").param("q", "phones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(put("/api/admin/catalog/products/" + catalogProductId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Updated Galaxy Phone","category":"PHONE","brand":"Example",
                                 "model":"Galaxy X1","variant":"256GB","barcode":"1234567890123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Galaxy Phone"))
                .andExpect(jsonPath("$.variant").value("256GB"));
        mockMvc.perform(patch("/api/admin/users/retailer@example.com/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"RETAILER"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/retailer/shop")
                        .header("Authorization", "Bearer " + retailerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value(""));
        mockMvc.perform(get("/api/retailer/shop")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/retailer/shop")
                        .header("Authorization", "Bearer " + retailerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"shopName":"Kigali Tech","phoneNumber":"0781234567",
                                 "address":"KN 5 Road","city":"Kigali"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shopName").value("Kigali Tech"));
        String retailerPriceResponse = mockMvc.perform(post("/api/retailer/prices")
                        .header("Authorization", "Bearer " + retailerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId":"%s","priceRwf":550000,"inStock":true}
                                """.formatted(catalogProductId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value("Updated Galaxy Phone"))
                .andExpect(jsonPath("$.shopName").value("Kigali Tech"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        String retailerPriceId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(retailerPriceResponse).path("id").asText();
        mockMvc.perform(get("/api/retailer/prices")
                        .header("Authorization", "Bearer " + shopperToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/shops/prices").param("q", "Galaxy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].priceRwf").value(550000));
        mockMvc.perform(put("/api/retailer/prices/" + retailerPriceId)
                        .header("Authorization", "Bearer " + retailerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId":"%s","priceRwf":525000,"inStock":false}
                                """.formatted(catalogProductId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priceRwf").value(525000))
                .andExpect(jsonPath("$.inStock").value(false));
        mockMvc.perform(get("/api/shops/prices").param("q", "Galaxy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(delete("/api/retailer/prices/" + retailerPriceId)
                        .header("Authorization", "Bearer " + retailerToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/admin/catalog/products/" + catalogProductId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/catalog/products").param("q", "phones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(delete("/api/admin/users/retailer@example.com")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"weak@example.com","password":"weak","role":"SHOPPER"}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"bad-email","password":"StrongPass1!","role":"SHOPPER"}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"bad-phone@example.com","phoneNumber":"123","password":"StrongPass1!"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/me/password")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"WrongPassword1!","newPassword":"NewPassword2!"}
                                """))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/me/password")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"StrongPass1!","newPassword":"weak"}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/me/password")
                        .header("Authorization", "Bearer " + shopperToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"StrongPass1!","newPassword":"NewPassword2!"}
                                """))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"shopper@example.com","password":"NewPassword2!"}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"shopper@example.com","password":"StrongPass1!"}
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/products").param("q", "phone"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NOT_CONFIGURED"))
                .andExpect(jsonPath("$.products.length()").value(0));
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchesToday").value(1))
                .andExpect(jsonPath("$.savedProducts").value(0))
                .andExpect(jsonPath("$.alertsSet").value(0))
                .andExpect(jsonPath("$.serpApiCalls").value(0))
                .andExpect(jsonPath("$.feedStatus").value("NOT_CONFIGURED"));
    }

    private String register(String email, String phone, String role) throws Exception {
        String phoneJson = phone == null ? "" : ",\"phoneNumber\":\"" + phone + "\"";
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"" + phoneJson
                                + ",\"password\":\"StrongPass1!\",\"role\":\"" + role + "\"}"))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(response).path("accessToken").asText();
    }

    private String login(String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
                .readTree(response).path("accessToken").asText();
    }
}
