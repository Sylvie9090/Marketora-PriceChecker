package com.example.pricechecker.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RetailerPriceRepository extends JpaRepository<RetailerPrice, String> {
    List<RetailerPrice> findByAccountEmailOrderByUpdatedAtDesc(String accountEmail);
    Optional<RetailerPrice> findByIdAndAccountEmail(String id, String accountEmail);
    Optional<RetailerPrice> findByAccountEmailAndProductId(String accountEmail, String productId);
    List<RetailerPrice> findByInStockTrueOrderByUpdatedAtDesc();
}
