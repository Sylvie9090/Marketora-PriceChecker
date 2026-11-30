# Price Checker

An Android product-search app with a Spring Boot backend and a Rwanda-first view of cross-border costs.

## Run

Open the project in Android Studio and run the `app` configuration, or build from the project root:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

The debug APK is written to `app\build\outputs\apk\debug\app-debug.apk`.

## Current behavior

- The Android app searches current marketplace listings through the backend; product feed credentials remain on the server.
- Accounts, roles, and passwords are managed by the backend. Signed-in users can change their password from Settings; the app stores its bearer token encrypted with the Android Keystore.
- The first administrator is provisioned on the backend from private environment settings. Public registration cannot create administrators.
- Shoppers can search the registered catalog of phones, laptops, headphones, tablets, and cameras; administrators can add products from the Admin tab. Catalog records identify products but do not claim to contain current prices.
- Shoppers can save live listings and keep price targets in their account across devices. Retailers can manage their shop contact/location details, publish or update RWF prices and stock status for catalog products, and shoppers can find in-stock local shop prices in search. Administrators can view accounts, change roles, register catalog products, and see product-feed status.
- Saved listings and price targets are persisted by the backend and scoped to the authenticated account. Price targets are stored only; scheduled price monitoring and push notifications are not enabled.
- No sample listings are substituted when the live feed is unavailable.
- Camera barcode scanning is not wired up.

## Backend (Spring Boot + MySQL)

The backend module provides server-side registration/login and authenticated password changes with BCrypt passwords and signed bearer tokens, shopper/retailer roles, an environment-provisioned administrator, admin-only account/role management and catalog registration, a public searchable product catalog, retailer-owned shop profiles and prices, user-scoped saved listings and price targets, and `GET /api/products?q=...` backed by SerpApi's Amazon Search API when configured, with eBay Browse as a fallback. `GET /api/shops/prices?q=...` exposes in-stock retailer prices publicly; retailer shop and price management uses authenticated `/api/retailer/shop` and `/api/retailer/prices` endpoints. Flyway seeds 15 example catalog products across phones, laptops, headphones, tablets, and cameras. Catalog products are not listings and have no invented price. Successful marketplace searches are saved in MySQL with their source and last-checked time.

Requirements: Java 21 and XAMPP with its MySQL/MariaDB server running on port 3306.

1. Make sure XAMPP's MySQL module is running on port 3306. XAMPP's bundled MariaDB is compatible.
2. Copy `.env.example` to `.env`; set a strong database password and generate a random `APP_JWT_SECRET` of at least 32 bytes. Set the bootstrap administrator email and a strong password. Keep `.env` private; it is git-ignored.
3. Create a dedicated `price_checker` database and `price_checker` database user in phpMyAdmin or the MariaDB command line, and grant that user access only to `price_checker`. Put the database user's password in `.env`. Do not use the MariaDB root account in the backend.
4. Run the server with `powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\backend\run-local.ps1`. Flyway creates the tables on first startup. The policy bypass applies only to that PowerShell process.
5. Sign-up: `POST /api/auth/register` with `{"email":"shopper@example.com","phoneNumber":"0781234567","password":"StrongPass1!","role":"SHOPPER"}`. Use `"RETAILER"` for a retailer account; administrator registration is blocked.
6. Login: `POST /api/auth/login` with email/password. Use its `accessToken` as `Authorization: Bearer <token>` for `GET /api/me` and admin APIs. `GET /api/admin/users` and `PATCH /api/admin/users/{email}/role` are administrator-only.
7. Browse the starter product catalog with `GET /api/catalog/products?q=phone`. Administrators add products with `POST /api/admin/catalog/products` using a bearer token and fields `name`, `category` (`PHONE`, `LAPTOP`, `HEADPHONES`, `TABLET`, or `CAMERA`), `brand`, and `model`; `variant`, `barcode`, `imageUrl`, and `description` are optional.
8. Search live marketplace listings with `GET /api/products?q=wireless%20headphones`. It returns source, marketplace, live listing prices, seller/listing links, optional shipping amount, and last-check time. Shipping destination/taxes are not verified; listing prices are not Kigali delivered totals.
9. Retailers use `PUT /api/retailer/shop` with `{"shopName":"Kigali Tech","phoneNumber":"0781234567","address":"KN 5 Road","city":"Kigali"}` to publish shop contact details. Add/update a catalog product price with `POST /api/retailer/prices` or `PUT /api/retailer/prices/{id}` and `{"productId":"<catalog-product-id>","priceRwf":550000,"inStock":true}`. `GET /api/retailer/prices` lists the retailer's own prices; `DELETE /api/retailer/prices/{id}` unpublishes a price. Shoppers can search available local prices with public `GET /api/shops/prices?q=phone`.
10. Authenticated users can manage saved live listings with `GET`/`POST /api/me/saved-products` and `DELETE /api/me/saved-products/{itemId}`. Save with `{"itemId":"AMAZON:B0..."};` the listing must have been returned by a live search.
11. Authenticated users can store one RWF price target per live listing with `GET`/`PUT /api/me/price-alerts` and `DELETE /api/me/price-alerts/{itemId}`. `PUT` accepts `{"itemId":"AMAZON:B0...","targetPriceRwf":800000}`. Targets persist on the backend, but automatic price polling and notifications are not configured.

Configure `SERPAPI_API_KEY` privately in `.env` to enable live Amazon search through SerpApi. When this key is absent, the backend uses eBay if its Production `EBAY_CLIENT_ID` and `EBAY_CLIENT_SECRET` are configured. Never commit provider credentials or place them in the Android app. The first server administrator is explicitly set with `APP_BOOTSTRAP_ADMIN_EMAIL` and `APP_BOOTSTRAP_ADMIN_PASSWORD`; public sign-up cannot assign administrator rights.

The Android emulator uses `http://10.0.2.2:8080` by default to reach the backend on the development computer. For a physical phone, configure the app's Gradle property `priceCheckerApiBaseUrl` to the computer's reachable LAN address, and allow the backend port through the local firewall. Production deployments must use HTTPS.

### Connect a physical Android phone to the development computer

1. Connect the phone and computer to the same trusted Wi-Fi network. Do not use a guest network that isolates devices.
2. Start the backend in a PowerShell window and leave it open:

   ```powershell
   powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\backend\run-local.ps1
   ```

3. Find the computer's Wi-Fi IPv4 address with `ipconfig` (for example, `10.95.67.240`). On the phone, find its Wi-Fi IP in network settings.
4. If Windows Firewall blocks the connection, run this from **Administrator PowerShell**, replacing the remote address with the phone's Wi-Fi IP. This allows only that phone to reach port 8080:

   ```powershell
   New-NetFirewallRule -DisplayName "PriceChecker backend from phone" -Direction Inbound -Action Allow -Protocol TCP -LocalPort 8080 -RemoteAddress 192.168.1.25 -Profile Private,Public
   ```

5. Build an APK configured for the computer's Wi-Fi IP, replacing the example address with the current one:

   ```powershell
   .\gradlew.bat :app:assembleDebug -PpriceCheckerApiBaseUrl=http://10.95.67.240:8080
   ```

6. Install `app\build\outputs\apk\debug\app-debug.apk` on the phone. While the backend and Wi-Fi connection are active, visit `http://10.95.67.240:8080/actuator/health` in the phone's browser; it should report `{"status":"UP"}`.

The Wi-Fi address can change, so rebuild with the new IP when needed. The debug APK allows local HTTP for development; production must use HTTPS. This connects the app to the backend but does not configure marketplace credentials: live Amazon search separately requires `SERPAPI_API_KEY` in the computer's `.env`.

## Live product data

The Amazon integration uses SerpApi's Amazon Search API (`engine=amazon`) and searches Amazon.com. Its API key is sent only by the backend. Amazon result prices are the marketplace's displayed prices; they do not prove availability or delivery to Rwanda. If SerpApi is not configured, the backend can use the official eBay Browse API with approved Production credentials. The app does not scrape retailer pages or contain provider keys. Live results display the listing's source price, seller when available, condition, item link, and last-checked time. USD amounts also show an approximate RWF equivalent using the illustrative rate of 1 USD = 1,375 RWF; the original USD price remains visible. This is not a live exchange rate, and non-USD prices are not converted.

**A Kigali delivered total is deliberately not calculated yet.** eBay's optional shipping quote is not proof of delivery to Rwanda, and a dependable total also needs the actual forwarding/delivery charge, a verified currency rate, product customs classification, and current Rwanda duties/taxes. Until those inputs come from approved providers and verified rules, the app labels the total unavailable instead of presenting a misleading estimate. The backend still requires a running MySQL service; no external credentials or service approvals are included in this repository.
