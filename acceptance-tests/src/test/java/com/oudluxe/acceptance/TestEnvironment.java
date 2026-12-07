package com.oudluxe.acceptance;

import com.oudluxe.contracts.DomainEvent;
import com.oudluxe.inventory.InventoryServiceApplication;
import com.oudluxe.notification.NotificationServiceApplication;
import com.oudluxe.order.OrderServiceApplication;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.kafka.test.EmbeddedKafkaKraftBroker;

import java.util.Map;
import java.util.concurrent.ExecutionException;

final class TestEnvironment implements AutoCloseable {

    private final EmbeddedKafkaKraftBroker kafka = new EmbeddedKafkaKraftBroker(1, 1);
    private final FrankfurterStub frankfurter;
    private final ConfigurableApplicationContext inventory;
    private final ConfigurableApplicationContext order;
    private ConfigurableApplicationContext notification;
    private final Api api;

    private TestEnvironment(boolean exchangeRatesUp, boolean withNotification) {
        kafka.afterPropertiesSet();
        frankfurter = new FrankfurterStub(exchangeRatesUp);
        inventory = InventoryServiceApplication.start(commonArgs());
        order = OrderServiceApplication.start(commonArgs());
        if (withNotification) {
            startNotification();
        }
        api = new Api("http://localhost:" + portOf(order), "http://localhost:" + portOf(inventory));
    }

    static TestEnvironment start(boolean exchangeRatesUp, boolean withNotification) {
        return new TestEnvironment(exchangeRatesUp, withNotification);
    }

    Api api() {
        return api;
    }

    String bootstrapServers() {
        return kafka.getBrokersAsString();
    }

    <T> T inventoryBean(Class<T> type) {
        return inventory.getBean(type);
    }

    void startNotification() {
        notification = NotificationServiceApplication.start(commonArgs());
    }

    void publish(String topic, String key, DomainEvent event) {
        try (KafkaProducer<String, Object> producer = new KafkaProducer<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class))) {
            producer.send(new ProducerRecord<>(topic, key, event)).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void close() {
        if (notification != null) {
            notification.close();
        }
        order.close();
        inventory.close();
        frankfurter.close();
        kafka.destroy();
    }

    private String[] commonArgs() {
        return new String[]{
                "--server.port=0",
                "--spring.main.banner-mode=off",
                "--spring.kafka.bootstrap-servers=" + kafka.getBrokersAsString(),
                "--oudluxe.frankfurter.base-url=" + frankfurter.baseUrl()
        };
    }

    private static int portOf(ConfigurableApplicationContext context) {
        return Integer.parseInt(context.getEnvironment().getProperty("local.server.port"));
    }
}
