package com.example.pricecheckerapplicationproject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class ProductCatalog {
    private static volatile List<CatalogProduct> products = Collections.emptyList();

    private ProductCatalog() {
    }

    static List<CatalogProduct> all() {
        return products;
    }

    static synchronized void replace(List<CatalogProduct> updated) {
        products = Collections.unmodifiableList(new ArrayList<>(updated));
    }

    static List<CatalogProduct> search(String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) return products;
        List<CatalogProduct> matches = new ArrayList<>();
        for (CatalogProduct product : products) {
            String searchable = (product.name + " " + product.category + " " + product.brand + " "
                    + product.categoryLabel() + " " + product.model + " " + value(product.variant) + " "
                    + value(product.barcode)).toLowerCase(Locale.ROOT);
            if (searchable.contains(normalized)) matches.add(product);
        }
        return matches;
    }

    private static String value(String text) {
        return text == null ? "" : text;
    }
}
