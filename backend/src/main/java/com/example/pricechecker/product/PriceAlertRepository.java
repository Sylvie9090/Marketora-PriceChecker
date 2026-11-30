package com.example.pricechecker.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PriceAlertRepository extends JpaRepository<PriceAlert, String> {
    List<PriceAlert> findAllByAccountEmailOrderByUpdatedAtDesc(String accountEmail);

    Optional<PriceAlert> findByAccountEmailAndProductItemId(String accountEmail, String productItemId);

    void deleteByAccountEmailAndProductItemId(String accountEmail, String productItemId);

    void deleteAllByAccountEmail(String accountEmail);
}
