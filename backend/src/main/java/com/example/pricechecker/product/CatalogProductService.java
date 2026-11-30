package com.example.pricechecker.product;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

import static com.example.pricechecker.product.ProductDtos.CatalogProductRequest;
import static com.example.pricechecker.product.ProductDtos.CatalogProductResponse;

@Service
public class CatalogProductService {
    private final CatalogProductRepository products;

    public CatalogProductService(CatalogProductRepository products) {
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<CatalogProductResponse> search(String query, int limit) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return products.findAllByEnabledTrueOrderByCategoryAscNameAsc().stream()
                .filter(product -> normalizedQuery.isEmpty()
                        || searchableText(product).contains(normalizedQuery)
                        || categoryMatches(product.getCategory(), normalizedQuery))
                .limit(limit)
                .map(CatalogProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CatalogProductResponse> listForAdministrator() {
        return products.findAllByOrderByCategoryAscNameAsc().stream()
                .map(CatalogProductResponse::from)
                .toList();
    }

    @Transactional
    public CatalogProductResponse create(CatalogProductRequest request) {
        String barcode = request.barcode() == null || request.barcode().isBlank()
                ? null : request.barcode().trim();
        if (barcode != null && products.existsByBarcodeIgnoreCase(barcode)) {
            throw new CatalogProductConflictException("A product with that barcode is already registered.");
        }
        CatalogProduct product = new CatalogProduct(
                request.name(), request.category(), request.brand(), request.model(),
                request.variant(), barcode, request.imageUrl(), request.description());
        return CatalogProductResponse.from(products.save(product));
    }

    @Transactional
    public CatalogProductResponse update(String id, CatalogProductRequest request) {
        CatalogProduct product = findProduct(id);
        String barcode = request.barcode() == null || request.barcode().isBlank()
                ? null : request.barcode().trim();
        if (barcode != null && products.existsByBarcodeIgnoreCaseAndIdNot(barcode, id)) {
            throw new CatalogProductConflictException("A product with that barcode is already registered.");
        }
        product.update(request.name(), request.category(), request.brand(), request.model(),
                request.variant(), barcode, request.imageUrl(), request.description());
        return CatalogProductResponse.from(product);
    }

    @Transactional
    public CatalogProductResponse setEnabled(String id, boolean enabled) {
        CatalogProduct product = findProduct(id);
        product.setEnabled(enabled);
        return CatalogProductResponse.from(product);
    }

    private CatalogProduct findProduct(String id) {
        return products.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Catalog product not found."));
    }

    private static String searchableText(CatalogProduct product) {
        return (product.getName() + " " + product.getCategory() + " " + product.getBrand()
                + " " + product.getModel() + " " + safe(product.getVariant())
                + " " + safe(product.getBarcode())).toLowerCase(Locale.ROOT);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static boolean categoryMatches(CatalogCategory category, String query) {
        switch (category) {
            case PHONE:
                return "phones".equals(query) || "smartphones".equals(query);
            case LAPTOP:
                return "laptops".equals(query) || "computers".equals(query);
            case HEADPHONES:
                return "headphone".equals(query);
            case TABLET:
                return "tablets".equals(query);
            case CAMERA:
                return "cameras".equals(query);
            default:
                return false;
        }
    }
}
