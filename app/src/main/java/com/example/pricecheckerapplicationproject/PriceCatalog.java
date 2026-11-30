package com.example.pricecheckerapplicationproject;

import java.util.Collections;
import java.util.ArrayList;
import java.util.List;

public final class PriceCatalog {
    public static final double SAMPLE_USD_TO_RWF = 1375.0;
    private static volatile List<PriceProduct> products = Collections.emptyList();

    private PriceCatalog() {
    }

    public static List<PriceProduct> all() {
        return products;
    }

    public static synchronized void merge(List<PriceProduct> incoming) {
        List<PriceProduct> merged = new ArrayList<>(products);
        for (PriceProduct product : incoming) {
            merged.removeIf(existing -> existing.id.equals(product.id));
            merged.add(product);
        }
        products = Collections.unmodifiableList(merged);
    }

    public static PriceProduct findById(String id) {
        for (PriceProduct product : products) {
            if (product.id.equals(id)) return product;
        }
        return null;
    }

    public static PriceProduct findByBarcode(String barcode) {
        return null;
    }

    public static List<PriceProduct> search(String input) {
        String query = input == null ? "" : input.trim().toLowerCase(java.util.Locale.ROOT);
        if (query.isEmpty()) return products;
        List<PriceProduct> matches = new ArrayList<>();
        for (PriceProduct product : products) {
            if (product.name.toLowerCase(java.util.Locale.ROOT).contains(query)
                    || product.category.toLowerCase(java.util.Locale.ROOT).contains(query)) {
                matches.add(product);
            }
        }
        return matches;
    }

    public static PriceProduct bestMatch(String input) {
        List<PriceProduct> matches = search(input);
        return matches.isEmpty() ? null : matches.get(0);
    }
}
