package com.oudluxe.order.domain.pricing;

import com.oudluxe.order.domain.Channel;

public class PricingStrategyFactory {

    public PricingStrategy forChannel(Channel channel) {
        return switch (channel) {
            case ONLINE -> new RetailPricing();
            case MARKET -> new MarketPricing();
            case WHOLESALE -> new WholesalePricing();
        };
    }
}
