package com.example.pricecheckerapplicationproject;

final class CatalogProduct {
    final String id;
    final String name;
    final String category;
    final String brand;
    final String model;
    final String variant;
    final String barcode;
    final String imageUrl;
    final String description;
    final boolean enabled;

    CatalogProduct(
            String id,
            String name,
            String category,
            String brand,
            String model,
            String variant,
            String barcode,
            String imageUrl,
            String description,
            boolean enabled
    ) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.brand = brand;
        this.model = model;
        this.variant = variant;
        this.barcode = barcode;
        this.imageUrl = imageUrl;
        this.description = description;
        this.enabled = enabled;
    }

    String categoryLabel() {
        switch (category) {
            case "PHONE":
                return "Phones";
            case "LAPTOP":
                return "Laptops";
            case "HEADPHONES":
                return "Headphones";
            case "TABLET":
                return "Tablets";
            case "CAMERA":
                return "Cameras";
            default:
                return category;
        }
    }
}
