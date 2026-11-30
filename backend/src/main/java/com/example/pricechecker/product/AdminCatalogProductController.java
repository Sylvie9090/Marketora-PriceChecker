package com.example.pricechecker.product;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.example.pricechecker.product.ProductDtos.CatalogProductRequest;
import static com.example.pricechecker.product.ProductDtos.CatalogProductResponse;

@RestController
@RequestMapping("/api/admin/catalog/products")
public class AdminCatalogProductController {
    private final CatalogProductService catalogProductService;

    public AdminCatalogProductController(CatalogProductService catalogProductService) {
        this.catalogProductService = catalogProductService;
    }

    @GetMapping
    public List<CatalogProductResponse> list() {
        return catalogProductService.listForAdministrator();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CatalogProductResponse create(@Valid @RequestBody CatalogProductRequest request) {
        return catalogProductService.create(request);
    }

    @PutMapping("/{id}")
    public CatalogProductResponse update(
            @PathVariable String id,
            @Valid @RequestBody CatalogProductRequest request
    ) {
        return catalogProductService.update(id, request);
    }

    @PatchMapping("/{id}/enabled")
    public CatalogProductResponse setEnabled(
            @PathVariable String id,
            @org.springframework.web.bind.annotation.RequestParam boolean enabled
    ) {
        return catalogProductService.setEnabled(id, enabled);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        catalogProductService.setEnabled(id, false);
    }
}
