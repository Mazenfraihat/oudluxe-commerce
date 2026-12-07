package com.oudluxe.order.application;

import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.PriceQuote;
import com.oudluxe.order.infrastructure.InMemoryProductCatalog;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogServiceTest {

    @Test
    void listsProductsConvertedWithTheQuotedRate() {
        CatalogService service = new CatalogService(new InMemoryProductCatalog(),
                target -> new PriceQuote(CurrencyCode.JOD, new BigDecimal("0.709"), true));

        ProductListing listing = service.list(CurrencyCode.JOD);

        assertThat(listing.currency()).isEqualTo(CurrencyCode.JOD);
        assertThat(listing.ratesAvailable()).isTrue();
        assertThat(listing.products()).hasSize(4);
        assertThat(listing.products().getFirst().sku()).isEqualTo("OUD-AMBER");
        assertThat(listing.products().getFirst().price()).isEqualTo(Money.of("24.82"));
        assertThat(listing.products().getFirst().priceUsd()).isEqualTo(Money.of("35.00"));
    }

    @Test
    void fallsBackToUsdPricesWhenRatesAreUnavailable() {
        CatalogService service = new CatalogService(new InMemoryProductCatalog(), target -> PriceQuote.unavailable());

        ProductListing listing = service.list(CurrencyCode.JOD);

        assertThat(listing.currency()).isEqualTo(CurrencyCode.USD);
        assertThat(listing.ratesAvailable()).isFalse();
        assertThat(listing.products().getFirst().price()).isEqualTo(Money.of("35.00"));
    }
}
