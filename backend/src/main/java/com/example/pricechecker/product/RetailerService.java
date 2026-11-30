package com.example.pricechecker.product;

import com.example.pricechecker.account.AccountRole;
import com.example.pricechecker.account.UserAccount;
import com.example.pricechecker.account.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.example.pricechecker.product.RetailerDtos.*;

@Service
public class RetailerService {
    private final RetailerShopRepository shops;
    private final RetailerPriceRepository prices;
    private final CatalogProductRepository products;
    private final UserAccountRepository accounts;

    public RetailerService(
            RetailerShopRepository shops, RetailerPriceRepository prices,
            CatalogProductRepository products, UserAccountRepository accounts
    ) {
        this.shops = shops;
        this.prices = prices;
        this.products = products;
        this.accounts = accounts;
    }

    @Transactional(readOnly = true)
    public ShopResponse shop(String email) {
        return shops.findById(email).map(ShopResponse::from)
                .orElse(new ShopResponse("", "", "", "", null));
    }

    @Transactional
    public ShopResponse saveShop(String email, ShopRequest request) {
        requireRetailer(email);
        RetailerShop shop = shops.findById(email).orElseGet(() ->
                new RetailerShop(email, request.shopName(), request.phoneNumber(),
                        request.address(), request.city()));
        shop.update(request.shopName(), request.phoneNumber(), request.address(), request.city());
        return ShopResponse.from(shops.save(shop));
    }

    @Transactional(readOnly = true)
    public List<PriceResponse> myPrices(String email) {
        RetailerShop shop = shops.findById(email).orElse(null);
        if (shop == null) return List.of();
        return prices.findByAccountEmailOrderByUpdatedAtDesc(email).stream()
                .map(price -> PriceResponse.from(price, shop)).toList();
    }

    @Transactional
    public PriceResponse savePrice(String email, String id, PriceRequest request) {
        requireRetailer(email);
        RetailerShop shop = shops.findById(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Save your shop details first."));
        CatalogProduct product = products.findById(request.productId())
                .filter(CatalogProduct::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product is unavailable."));
        RetailerPrice price;
        if (id == null) {
            price = prices.findByAccountEmailAndProductId(email, product.getId())
                    .orElseGet(() -> new RetailerPrice(email, product, request.priceRwf(), request.inStock()));
        } else {
            price = prices.findByIdAndAccountEmail(id, email)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            if (!price.getProduct().getId().equals(product.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product cannot be changed.");
            }
        }
        price.update(request.priceRwf(), request.inStock());
        return PriceResponse.from(prices.save(price), shop);
    }

    @Transactional
    public void deletePrice(String email, String id) {
        requireRetailer(email);
        RetailerPrice price = prices.findByIdAndAccountEmail(id, email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        prices.delete(price);
    }

    @Transactional(readOnly = true)
    public List<PriceResponse> publicPrices(String query, int limit) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        Map<String, RetailerShop> shopsByAccount = shops.findAll().stream()
                .collect(Collectors.toMap(RetailerShop::getAccountEmail, Function.identity()));
        return prices.findByInStockTrueOrderByUpdatedAtDesc().stream()
                .filter(price -> shopsByAccount.containsKey(price.getAccountEmail()))
                .filter(price -> price.getProduct().isEnabled())
                .filter(price -> {
                    if (normalized.isEmpty()) return true;
                    CatalogProduct product = price.getProduct();
                    RetailerShop shop = shopsByAccount.get(price.getAccountEmail());
                    return (product.getName() + " " + product.getBrand() + " "
                            + product.getModel() + " " + shop.getShopName() + " "
                            + shop.getCity()).toLowerCase(Locale.ROOT).contains(normalized);
                })
                .limit(limit)
                .map(price -> PriceResponse.from(price, shopsByAccount.get(price.getAccountEmail())))
                .toList();
    }

    private void requireRetailer(String email) {
        UserAccount account = accounts.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (account.getRole() != AccountRole.RETAILER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
