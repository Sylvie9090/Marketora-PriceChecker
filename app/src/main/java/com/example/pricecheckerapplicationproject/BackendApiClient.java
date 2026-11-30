package com.example.pricecheckerapplicationproject;

import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class BackendApiClient {
    static final class Account {
        final String id;
        final String email;
        final String phoneNumber;
        final UserRole role;
        final String status;

        Account(String id, String email, String phoneNumber, UserRole role, String status) {
            this.id = id;
            this.email = email;
            this.phoneNumber = phoneNumber;
            this.role = role;
            this.status = status;
        }
    }

    static final class Session {
        final String accessToken;
        final Account account;

        Session(String accessToken, Account account) {
            this.accessToken = accessToken;
            this.account = account;
        }
    }

    static final class ProductSearch {
        final List<PriceProduct> products;
        final String source;
        final String status;
        final String message;

        ProductSearch(List<PriceProduct> products, String source, String status, String message) {
            this.products = products;
            this.source = source;
            this.status = status;
            this.message = message;
        }
    }

    static final class PriceAlert {
        final PriceProduct product;
        final double targetPriceRwf;

        PriceAlert(PriceProduct product, double targetPriceRwf) {
            this.product = product;
            this.targetPriceRwf = targetPriceRwf;
        }
    }

    static final class AdminStats {
        final long searchesToday;
        final long savedProducts;
        final long alertsSet;
        final long serpApiCalls;
        final String lastSuccessfulSearchAt;
        final String feedStatus;

        AdminStats(
                long searchesToday,
                long savedProducts,
                long alertsSet,
                long serpApiCalls,
                String lastSuccessfulSearchAt,
                String feedStatus
        ) {
            this.searchesToday = searchesToday;
            this.savedProducts = savedProducts;
            this.alertsSet = alertsSet;
            this.serpApiCalls = serpApiCalls;
            this.lastSuccessfulSearchAt = lastSuccessfulSearchAt;
            this.feedStatus = feedStatus;
        }
    }

    static final class RetailerShop {
        final String shopName;
        final String phoneNumber;
        final String address;
        final String city;

        RetailerShop(String shopName, String phoneNumber, String address, String city) {
            this.shopName = shopName;
            this.phoneNumber = phoneNumber;
            this.address = address;
            this.city = city;
        }

        boolean isConfigured() {
            return !shopName.trim().isEmpty();
        }
    }

    static final class RetailerPrice {
        final String id;
        final String productId;
        final String productName;
        final double priceRwf;
        final boolean inStock;
        final String shopName;
        final String phoneNumber;
        final String address;
        final String city;

        RetailerPrice(String id, String productId, String productName, double priceRwf,
                      boolean inStock, String shopName, String phoneNumber,
                      String address, String city) {
            this.id = id;
            this.productId = productId;
            this.productName = productName;
            this.priceRwf = priceRwf;
            this.inStock = inStock;
            this.shopName = shopName;
            this.phoneNumber = phoneNumber;
            this.address = address;
            this.city = city;
        }
    }

    static final class ApiException extends IOException {
        final int statusCode;

        ApiException(int statusCode, String message) {
            super(message);
            this.statusCode = statusCode;
        }
    }

    private final String baseUrl;

    BackendApiClient(String baseUrl) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    Session register(String email, String phoneNumber, String password, UserRole role)
            throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
            body.put("role", role.name());
            if (phoneNumber != null && !phoneNumber.isEmpty()) {
                body.put("phoneNumber", phoneNumber);
            }
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare account registration.", exception);
        }
        return sessionFrom(request("POST", "/api/auth/register", body, null));
    }

    Session login(String email, String password) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare login request.", exception);
        }
        return sessionFrom(request("POST", "/api/auth/login", body, null));
    }

    Account currentAccount(String token) throws IOException {
        return accountFrom(request("GET", "/api/me", null, token));
    }

    void changePassword(String token, String currentPassword, String newPassword) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("currentPassword", currentPassword);
            body.put("newPassword", newPassword);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare password change.", exception);
        }
        request("PUT", "/api/me/password", body, token);
    }

    List<Account> listAccounts(String token) throws IOException {
        JSONArray response;
        try {
            response = new JSONArray(requestBody("GET", "/api/admin/users", null, token));
        } catch (JSONException exception) {
            throw new IOException("The backend returned an invalid account list.", exception);
        }
        List<Account> accounts = new ArrayList<>();
        for (int i = 0; i < response.length(); i++) {
            accounts.add(accountFrom(response.optJSONObject(i)));
        }
        return accounts;
    }

    AdminStats adminDashboardStats(String token) throws IOException {
        JSONObject response = request("GET", "/api/admin/dashboard", null, token);
        return new AdminStats(
                response.optLong("searchesToday", 0),
                response.optLong("savedProducts", 0),
                response.optLong("alertsSet", 0),
                response.optLong("serpApiCalls", 0),
                nullableString(response, "lastSuccessfulSearchAt"),
                requiredString(response, "feedStatus"));
    }

    List<CatalogProduct> listCatalogProducts(String query) throws IOException {
        String path = "/api/catalog/products?limit=100";
        if (query != null && !query.trim().isEmpty()) {
            path += "&q=" + Uri.encode(query.trim());
        }
        JSONArray response;
        try {
            response = new JSONArray(requestBody("GET", path, null, null));
        } catch (JSONException exception) {
            throw new IOException("The backend returned an invalid product catalog.", exception);
        }
        List<CatalogProduct> products = new ArrayList<>();
        for (int i = 0; i < response.length(); i++) {
            products.add(catalogProductFrom(response.optJSONObject(i)));
        }
        return products;
    }

    RetailerShop retailerShop(String token) throws IOException {
        JSONObject response = request("GET", "/api/retailer/shop", null, token);
        return new RetailerShop(
                response.optString("shopName", ""),
                response.optString("phoneNumber", ""),
                response.optString("address", ""),
                response.optString("city", ""));
    }

    RetailerShop saveRetailerShop(
            String token, String shopName, String phoneNumber, String address, String city
    ) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("shopName", shopName);
            body.put("phoneNumber", phoneNumber);
            body.put("address", address);
            body.put("city", city);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare shop details.", exception);
        }
        JSONObject response = request("PUT", "/api/retailer/shop", body, token);
        return new RetailerShop(
                response.optString("shopName", ""),
                response.optString("phoneNumber", ""),
                response.optString("address", ""),
                response.optString("city", ""));
    }

    List<RetailerPrice> listRetailerPrices(String token) throws IOException {
        return retailerPrices(requestBody("GET", "/api/retailer/prices", null, token));
    }

    List<RetailerPrice> searchRetailerPrices(String query) throws IOException {
        String path = "/api/shops/prices?limit=50";
        if (query != null && !query.trim().isEmpty()) path += "&q=" + Uri.encode(query.trim());
        return retailerPrices(requestBody("GET", path, null, null));
    }

    RetailerPrice saveRetailerPrice(
            String token, String id, String productId, double priceRwf, boolean inStock
    ) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("productId", productId);
            body.put("priceRwf", priceRwf);
            body.put("inStock", inStock);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare retailer price.", exception);
        }
        String method = id == null ? "POST" : "PUT";
        String path = id == null ? "/api/retailer/prices"
                : "/api/retailer/prices/" + Uri.encode(id);
        return retailerPrice(request(method, path, body, token));
    }

    void removeRetailerPrice(String token, String id) throws IOException {
        request("DELETE", "/api/retailer/prices/" + Uri.encode(id), null, token);
    }

    private List<RetailerPrice> retailerPrices(String responseBody) throws IOException {
        JSONArray response;
        try {
            response = new JSONArray(responseBody);
        } catch (JSONException exception) {
            throw new IOException("The backend returned an invalid retailer price list.", exception);
        }
        List<RetailerPrice> prices = new ArrayList<>();
        for (int i = 0; i < response.length(); i++) {
            prices.add(retailerPrice(response.optJSONObject(i)));
        }
        return prices;
    }

    private RetailerPrice retailerPrice(JSONObject response) throws IOException {
        if (response == null) throw new IOException("The backend returned an invalid retailer price.");
        Double price = decimalValue(response, "priceRwf");
        if (price == null || price <= 0) throw new IOException("The backend returned an invalid retailer price.");
        return new RetailerPrice(
                requiredString(response, "id"),
                requiredString(response, "productId"),
                requiredString(response, "productName"),
                price,
                response.optBoolean("inStock", false),
                response.optString("shopName", ""),
                response.optString("phoneNumber", ""),
                response.optString("address", ""),
                response.optString("city", ""));
    }

    List<CatalogProduct> listAdminCatalogProducts(String token) throws IOException {
        JSONArray response;
        try {
            response = new JSONArray(requestBody("GET", "/api/admin/catalog/products", null, token));
        } catch (JSONException exception) {
            throw new IOException("The backend returned an invalid administrator catalog.", exception);
        }
        List<CatalogProduct> products = new ArrayList<>();
        for (int i = 0; i < response.length(); i++) {
            products.add(catalogProductFrom(response.optJSONObject(i)));
        }
        return products;
    }

    CatalogProduct registerCatalogProduct(
            String token,
            String name,
            String category,
            String brand,
            String model,
            String variant,
            String barcode,
            String imageUrl,
            String description
    ) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("name", name);
            body.put("category", category);
            body.put("brand", brand);
            body.put("model", model);
            body.put("variant", variant);
            body.put("barcode", barcode);
            body.put("imageUrl", imageUrl);
            body.put("description", description);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare product registration.", exception);
        }
        return catalogProductFrom(request("POST", "/api/admin/catalog/products", body, token));
    }

    CatalogProduct updateCatalogProduct(
            String token,
            String id,
            String name,
            String category,
            String brand,
            String model,
            String variant,
            String barcode,
            String imageUrl,
            String description
    ) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("name", name);
            body.put("category", category);
            body.put("brand", brand);
            body.put("model", model);
            body.put("variant", variant);
            body.put("barcode", barcode);
            body.put("imageUrl", imageUrl);
            body.put("description", description);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare product update.", exception);
        }
        return catalogProductFrom(request(
                "PUT", "/api/admin/catalog/products/" + Uri.encode(id), body, token));
    }

    CatalogProduct setCatalogProductEnabled(String token, String id, boolean enabled) throws IOException {
        String path = "/api/admin/catalog/products/" + Uri.encode(id)
                + "/enabled?enabled=" + enabled;
        return catalogProductFrom(request("PATCH", path, null, token));
    }

    ProductSearch searchProducts(String query) throws IOException {
        String path = "/api/products?q=" + Uri.encode(query) + "&limit=20";
        JSONObject response = request("GET", path, null, null);
        JSONArray productsJson = response.optJSONArray("products");
        if (productsJson == null) {
            throw new IOException("The backend returned an invalid product search response.");
        }
        List<PriceProduct> products = new ArrayList<>();
        for (int i = 0; i < productsJson.length(); i++) {
            JSONObject listing = productsJson.optJSONObject(i);
            if (listing == null) {
                throw new IOException("The backend returned an invalid product listing.");
            }
            products.add(productFrom(listing));
        }
        return new ProductSearch(
                products,
                response.optString("source", ""),
                response.optString("status", ""),
                response.optString("message", ""));
    }

    List<PriceProduct> listSavedProducts(String token) throws IOException {
        JSONArray response;
        try {
            response = new JSONArray(requestBody("GET", "/api/me/saved-products", null, token));
        } catch (JSONException exception) {
            throw new IOException("The backend returned an invalid saved-products list.", exception);
        }
        List<PriceProduct> products = new ArrayList<>();
        for (int i = 0; i < response.length(); i++) {
            JSONObject saved = response.optJSONObject(i);
            if (saved == null) throw new IOException("The backend returned an invalid saved product.");
            products.add(productFrom(saved.optJSONObject("listing")));
        }
        return products;
    }

    void saveProduct(String token, String itemId) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("itemId", itemId);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare the saved-product request.", exception);
        }
        request("POST", "/api/me/saved-products", body, token);
    }

    void removeSavedProduct(String token, String itemId) throws IOException {
        request("DELETE", "/api/me/saved-products/" + Uri.encode(itemId), null, token);
    }

    List<PriceAlert> listPriceAlerts(String token) throws IOException {
        JSONArray response;
        try {
            response = new JSONArray(requestBody("GET", "/api/me/price-alerts", null, token));
        } catch (JSONException exception) {
            throw new IOException("The backend returned an invalid price-alert list.", exception);
        }
        List<PriceAlert> alerts = new ArrayList<>();
        for (int i = 0; i < response.length(); i++) {
            JSONObject alert = response.optJSONObject(i);
            if (alert == null) throw new IOException("The backend returned an invalid price alert.");
            alerts.add(priceAlertFrom(alert));
        }
        return alerts;
    }

    PriceAlert savePriceAlert(String token, String itemId, double targetPriceRwf) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("itemId", itemId);
            body.put("targetPriceRwf", targetPriceRwf);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare the price-alert request.", exception);
        }
        return priceAlertFrom(request("PUT", "/api/me/price-alerts", body, token));
    }

    void removePriceAlert(String token, String itemId) throws IOException {
        request("DELETE", "/api/me/price-alerts/" + Uri.encode(itemId), null, token);
    }

    private CatalogProduct catalogProductFrom(JSONObject response) throws IOException {
        if (response == null) throw new IOException("The backend returned an invalid catalog product.");
        String id = requiredString(response, "id");
        String name = requiredString(response, "name");
        String category = requiredString(response, "category");
        String brand = requiredString(response, "brand");
        String model = requiredString(response, "model");
        return new CatalogProduct(
                id,
                name,
                category,
                brand,
                model,
                response.optString("variant", null),
                response.optString("barcode", null),
                response.optString("imageUrl", null),
                response.optString("description", null),
                response.optBoolean("enabled", true));
    }

    private static String requiredString(JSONObject response, String field) throws IOException {
        String value = response.optString(field, "");
        if (value.isEmpty()) throw new IOException("The backend returned a catalog product without " + field + ".");
        return value;
    }

    Account updateRole(String token, String email, UserRole role) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("role", role.name());
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare role update.", exception);
        }
        String path = "/api/admin/users/" + Uri.encode(email) + "/role";
        return accountFrom(request("PATCH", path, body, token));
    }

    Account updateAccountStatus(String token, String email, String status) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("status", status);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare account status update.", exception);
        }
        return accountFrom(request("PATCH",
                "/api/admin/users/" + Uri.encode(email) + "/status", body, token));
    }

    void resetAccountPassword(String token, String email, String newPassword) throws IOException {
        JSONObject body = new JSONObject();
        try {
            body.put("newPassword", newPassword);
        } catch (JSONException exception) {
            throw new IOException("Unable to prepare password reset.", exception);
        }
        request("PUT", "/api/admin/users/" + Uri.encode(email) + "/password", body, token);
    }

    void deleteAccount(String token, String email) throws IOException {
        request("DELETE", "/api/admin/users/" + Uri.encode(email), null, token);
    }

    private Session sessionFrom(JSONObject response) throws IOException {
        String token = response.optString("accessToken", "");
        if (token.isEmpty()) throw new IOException("The backend did not return an access token.");
        return new Session(token, accountFrom(response.optJSONObject("account")));
    }

    private Account accountFrom(JSONObject response) throws IOException {
        if (response == null) throw new IOException("The backend returned an invalid account.");
        String roleName = response.optString("role", "");
        try {
            return new Account(
                    response.optString("id", ""),
                    response.getString("email"),
                    response.optString("phoneNumber", null),
                    UserRole.valueOf(roleName),
                    response.optString("status", "ACTIVE"));
        } catch (JSONException | IllegalArgumentException exception) {
            throw new IOException("The backend returned an invalid account.", exception);
        }
    }

    private PriceProduct productFrom(JSONObject listing) throws IOException {
        if (listing == null) throw new IOException("The backend returned an invalid product listing.");
        String itemId = listing.optString("itemId", "");
        String title = listing.optString("title", "");
        String currency = listing.optString("currency", "");
        String itemUrl = listing.optString("itemUrl", "");
        String source = listing.optString("source", "");
        if (itemId.isEmpty() || title.isEmpty() || currency.isEmpty()
                || itemUrl.isEmpty() || source.isEmpty() || !listing.has("price")) {
            throw new IOException("The backend returned an incomplete product listing.");
        }
        Double price = decimalValue(listing, "price");
        if (price == null || price < 0) {
            throw new IOException("The backend returned an invalid product price.");
        }
        return new PriceProduct(
                itemId,
                title,
                nullableString(listing, "imageUrl"),
                price,
                currency,
                decimalValue(listing, "shippingPrice"),
                nullableString(listing, "shippingCurrency"),
                source,
                itemUrl,
                nullableString(listing, "condition"),
                nullableString(listing, "seller"),
                nullableString(listing, "lastCheckedAt"));
    }

    private PriceAlert priceAlertFrom(JSONObject response) throws IOException {
        if (response == null) throw new IOException("The backend returned an invalid price alert.");
        Double target = decimalValue(response, "targetPriceRwf");
        if (target == null || target <= 0) {
            throw new IOException("The backend returned an invalid price-alert target.");
        }
        return new PriceAlert(productFrom(response.optJSONObject("listing")), target);
    }

    private static Double decimalValue(JSONObject object, String field) throws IOException {
        Object value = object.opt(field);
        if (value == null || value == JSONObject.NULL) return null;
        if (value instanceof Number) return ((Number) value).doubleValue();
        throw new IOException("The backend returned an invalid " + field + " value.");
    }

    private static String nullableString(JSONObject object, String field) throws IOException {
        Object value = object.opt(field);
        if (value == null || value == JSONObject.NULL) return null;
        if (value instanceof String) return (String) value;
        throw new IOException("The backend returned an invalid " + field + " value.");
    }

    private JSONObject request(String method, String path, JSONObject body, String token)
            throws IOException {
        String responseBody = requestBody(method, path, body, token);
        try {
            return responseBody.isEmpty() ? new JSONObject() : new JSONObject(responseBody);
        } catch (JSONException exception) {
            throw new IOException("The backend returned an invalid response.", exception);
        }
    }

    private String requestBody(String method, String path, JSONObject body, String token)
            throws IOException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(8_000);
            connection.setReadTimeout(12_000);
            connection.setRequestProperty("Accept", "application/json");
            if (token != null && !token.isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String responseBody = readBody(stream);
            if (status < 200 || status >= 300) {
                String message = "The backend request failed.";
                try {
                    message = new JSONObject(responseBody).optString("message", message);
                } catch (JSONException ignored) {
                    // Keep the generic error when the server response is not JSON.
                }
                throw new ApiException(status, message);
            }
            return responseBody;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String readBody(InputStream stream) throws IOException {
        if (stream == null) return "";
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        return body.toString();
    }
}
