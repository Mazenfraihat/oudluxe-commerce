package com.oudluxe.order.application;

import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.CurrencyConverter;
import com.oudluxe.order.domain.PriceQuote;
import com.oudluxe.order.domain.ProductCatalog;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogService {

    private final ProductCatalog catalog;
    private final CurrencyConverter currencyConverter;

    public CatalogService(ProductCatalog catalog, CurrencyConverter currencyConverter) {
        this.catalog = catalog;
        this.currencyConverter = currencyConverter;
    }

    public ProductListing list(CurrencyCode currency) {
        PriceQuote quote = currencyConverter.quote(currency);
        List<ListedProduct> products = catalog.findAll().stream()
                .map(product -> new ListedProduct(product.sku(), product.name(), product.priceUsd(),
                        quote.apply(product.priceUsd()).amount()))
                .toList();
        return new ProductListing(quote.currency(), quote.ratesAvailable(), products);
    }
}
