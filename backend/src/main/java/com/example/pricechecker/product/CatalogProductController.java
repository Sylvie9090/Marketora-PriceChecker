package com.example.pricechecker.product;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.example.pricechecker.product.ProductDtos.CatalogProductResponse;

@RestController
@Validated
@RequestMapping("/api/catalog/products")
public class CatalogProductController {
    private final CatalogProductService catalogProductService;

    public CatalogProductController(CatalogProductService catalogProductService) {
        this.catalogProductService = catalogProductService;
    }

    @GetMapping
    public List<CatalogProductResponse> search(
            @RequestParam(required = false, defaultValue = "") @Size(max = 200) String q,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit
    ) {
        return catalogProductService.search(q, limit);
    }
}
