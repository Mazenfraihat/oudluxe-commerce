package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.Channel;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PricingStrategyFactoryTest {

    private final PricingStrategyFactory factory = new PricingStrategyFactory();

    @Test
    void onlineUsesRetailPricing() {
        assertThat(factory.forChannel(Channel.ONLINE)).isInstanceOf(RetailPricing.class);
    }

    @Test
    void marketUsesMarketPricing() {
        assertThat(factory.forChannel(Channel.MARKET)).isInstanceOf(MarketPricing.class);
    }

    @Test
    void wholesaleUsesWholesalePricing() {
        assertThat(factory.forChannel(Channel.WHOLESALE)).isInstanceOf(WholesalePricing.class);
    }
}
