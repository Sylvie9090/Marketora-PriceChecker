package com.example.pricechecker.product;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductListingRepository extends JpaRepository<ProductListing, String> {
    Optional<ProductListing> findTopByOrderByLastCheckedAtDesc();
}
