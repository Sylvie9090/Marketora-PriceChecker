package com.example.pricechecker.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedProductRepository extends JpaRepository<SavedProduct, String> {
    List<SavedProduct> findAllByAccountEmailOrderBySavedAtDesc(String accountEmail);

    Optional<SavedProduct> findByAccountEmailAndProductItemId(String accountEmail, String productItemId);

    void deleteByAccountEmailAndProductItemId(String accountEmail, String productItemId);

    void deleteAllByAccountEmail(String accountEmail);
}
