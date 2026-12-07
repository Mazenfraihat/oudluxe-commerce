package com.oudluxe.order.web;

import com.oudluxe.order.application.CatalogService;
import com.oudluxe.order.domain.CurrencyCode;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final CatalogService catalogService;

    public ProductController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ProductListResponse list(@RequestParam(defaultValue = "USD") CurrencyCode currency) {
        return ProductListResponse.from(catalogService.list(currency));
    }
}
