package com.oudluxe.inventory.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class InventoryServiceConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
