package com.example.pricecheckerapplicationproject;

import org.junit.Test;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PriceCatalogTest {
    @Test
    public void doesNotReturnSampleProductsWithoutALiveFeed() {
        assertTrue(PriceCatalog.all().isEmpty());
        assertTrue(PriceCatalog.search("iPhone").isEmpty());
        assertNull(PriceCatalog.findById("iphone-15-128-black"));
        assertNull(PriceCatalog.findByBarcode("194644136999"));
    }
}
