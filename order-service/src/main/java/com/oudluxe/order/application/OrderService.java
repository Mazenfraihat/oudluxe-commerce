package com.oudluxe.order.application;

import com.oudluxe.contracts.OrderLine;
import com.oudluxe.contracts.OrderPlaced;
import com.oudluxe.order.domain.CurrencyConverter;
import com.oudluxe.order.domain.EventPublisher;
import com.oudluxe.order.domain.InvalidOrderException;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.OrderItem;
import com.oudluxe.order.domain.OrderNotFoundException;
import com.oudluxe.order.domain.OrderRepository;
import com.oudluxe.order.domain.ProductCatalog;
import com.oudluxe.order.domain.pricing.PricingStrategyFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final ProductCatalog catalog;
    private final PricingStrategyFactory pricingStrategyFactory;
    private final CurrencyConverter currencyConverter;
    private final OrderRepository orderRepository;
    private final EventPublisher eventPublisher;
    private final Clock clock;

    public OrderService(ProductCatalog catalog, PricingStrategyFactory pricingStrategyFactory,
                        CurrencyConverter currencyConverter, OrderRepository orderRepository,
                        EventPublisher eventPublisher, Clock clock) {
        this.catalog = catalog;
        this.pricingStrategyFactory = pricingStrategyFactory;
        this.currencyConverter = currencyConverter;
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public Order placeOrder(PlaceOrderCommand command) {
        List<OrderItem> items = command.lines().stream().map(this::toItem).toList();
        Money totalUsd = pricingStrategyFactory.forChannel(command.channel()).price(items);
        Order order = Order.builder()
                .customerEmail(command.customerEmail())
                .channel(command.channel())
                .items(items)
                .totalUsd(totalUsd)
                .displayTotal(currencyConverter.quote(command.currency()).apply(totalUsd))
                .createdAt(clock.instant())
                .build();
        orderRepository.save(order);
        eventPublisher.publish(orderPlacedFor(order));
        return order;
    }

    public Order getOrder(UUID id) {
        return orderRepository.findById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    private OrderItem toItem(PlaceOrderCommand.Line line) {
        return catalog.findBySku(line.sku())
                .map(product -> new OrderItem(product.sku(), product.name(), line.quantity(), product.priceUsd()))
                .orElseThrow(() -> new InvalidOrderException("Unknown SKU " + line.sku()));
    }

    private OrderPlaced orderPlacedFor(Order order) {
        List<OrderLine> lines = order.items().stream()
                .map(item -> new OrderLine(item.sku(), item.quantity()))
                .toList();
        return new OrderPlaced(UUID.randomUUID(), clock.instant(), order.id(), order.customerEmail(), lines);
    }
}
