package com.example.pricechecker.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface SearchActivityRepository extends JpaRepository<SearchActivity, String> {
    long countByRecordedAtGreaterThanEqual(Instant since);

    long countBySerpApiCallTrue();
}
