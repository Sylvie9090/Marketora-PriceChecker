package com.example.pricecheckerapplicationproject;

import java.util.Arrays;
import java.util.List;

public final class PriceProduct {
    public final String id;
    public final String name;
    public final String category;
    public final String icon;
    public final String imageUrl;
    public final String barcode;
    public final List<String> aliases;
    public final double priceUsd;
    public final double shippingUsd;
    public final double claimedOriginalUsd;
    public final double averageUsd;
    public final double lowUsd;
    public final double highUsd;
    public final double sellerRating;
    public final boolean inStock;
    public final double[] history;
    public final boolean live;
    public final String currency;
    public final Double shippingPrice;
    public final String shippingCurrency;
    public final String source;
    public final String itemUrl;
    public final String condition;
    public final String seller;
    public final String lastCheckedAt;

    public PriceProduct(
            String id,
            String name,
            String category,
            String icon,
            String imageUrl,
            String barcode,
            double priceUsd,
            double shippingUsd,
            double claimedOriginalUsd,
            double averageUsd,
            double lowUsd,
            double highUsd,
            double sellerRating,
            boolean inStock,
            double[] history,
            String... aliases
    ) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.icon = icon;
        this.imageUrl = imageUrl;
        this.barcode = barcode;
        this.priceUsd = priceUsd;
        this.shippingUsd = shippingUsd;
        this.claimedOriginalUsd = claimedOriginalUsd;
        this.averageUsd = averageUsd;
        this.lowUsd = lowUsd;
        this.highUsd = highUsd;
        this.sellerRating = sellerRating;
        this.inStock = inStock;
        this.history = Arrays.copyOf(history, history.length);
        this.aliases = Arrays.asList(aliases);
        this.live = false;
        this.currency = "USD";
        this.shippingPrice = shippingUsd;
        this.shippingCurrency = "USD";
        this.source = "SAMPLE";
        this.itemUrl = null;
        this.condition = null;
        this.seller = null;
        this.lastCheckedAt = null;
    }

    public PriceProduct(
            String id,
            String name,
            String imageUrl,
            double price,
            String currency,
            Double shippingPrice,
            String shippingCurrency,
            String source,
            String itemUrl,
            String condition,
            String seller,
            String lastCheckedAt
    ) {
        this.id = id;
        this.name = name;
        this.category = "Marketplace listing";
        this.icon = "▣";
        this.imageUrl = imageUrl;
        this.barcode = null;
        this.aliases = java.util.Collections.emptyList();
        this.priceUsd = price;
        this.shippingUsd = shippingPrice == null ? 0 : shippingPrice;
        this.claimedOriginalUsd = 0;
        this.averageUsd = 0;
        this.lowUsd = 0;
        this.highUsd = 0;
        this.sellerRating = 0;
        this.inStock = true;
        this.history = new double[0];
        this.live = true;
        this.currency = currency;
        this.shippingPrice = shippingPrice;
        this.shippingCurrency = shippingCurrency;
        this.source = source;
        this.itemUrl = itemUrl;
        this.condition = condition;
        this.seller = seller;
        this.lastCheckedAt = lastCheckedAt;
    }

    public int dealScore() {
        double range = highUsd - lowUsd;
        double priceScore = range <= 0 ? 50 : clamp(100 - ((priceUsd - lowUsd) / range * 100));
        double sellerScore = clamp(sellerRating * 20);
        double shippingScore = clamp(100 - shippingUsd);
        double stockScore = inStock ? 100 : 0;
        return (int) Math.round(priceScore * 0.45 + sellerScore * 0.25
                + shippingScore * 0.15 + stockScore * 0.15);
    }

    public boolean hasInflatedDiscountClaim() {
        if (claimedOriginalUsd <= 0 || averageUsd <= 0 || claimedOriginalUsd <= priceUsd) {
            return false;
        }
        double claimedDiscountPercent = (claimedOriginalUsd - priceUsd) / claimedOriginalUsd * 100;
        return claimedOriginalUsd > averageUsd * 1.15 && claimedDiscountPercent >= 15;
    }

    public double estimatedTotalRwf(double exchangeRate) {
        return (priceUsd + shippingUsd) * exchangeRate;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(100, value));
    }
}
