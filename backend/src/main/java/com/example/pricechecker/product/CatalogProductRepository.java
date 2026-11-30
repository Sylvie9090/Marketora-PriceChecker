package com.example.pricechecker.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CatalogProductRepository extends JpaRepository<CatalogProduct, String> {
    List<CatalogProduct> findAllByOrderByCategoryAscNameAsc();
    List<CatalogProduct> findAllByEnabledTrueOrderByCategoryAscNameAsc();

    boolean existsByBarcodeIgnoreCase(String barcode);

    boolean existsByBarcodeIgnoreCaseAndIdNot(String barcode, String id);
}
