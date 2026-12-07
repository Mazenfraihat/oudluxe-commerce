package com.oudluxe.acceptance;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.awaitility.Awaitility.await;

final class Api {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient client = HttpClient.newHttpClient();
    private final String orderUrl;
    private final String inventoryUrl;

    Api(String orderUrl, String inventoryUrl) {
        this.orderUrl = orderUrl;
        this.inventoryUrl = inventoryUrl;
    }

    static String orderJson(String email, String channel, String sku, int quantity) {
        return """
                {"customerEmail":"%s","channel":"%s","items":[{"sku":"%s","quantity":%d}]}""".formatted(email, channel, sku, quantity);
    }

    ApiResponse get(String url) {
        return send(HttpRequest.newBuilder(URI.create(url)).GET());
    }

    ApiResponse post(String url, String json) {
        return send(HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    ApiResponse placeOrder(String json) {
        return post(orderUrl + "/api/v1/orders", json);
    }

    ApiResponse order(String id) {
        return get(orderUrl + "/api/v1/orders/" + id);
    }

    ApiResponse products(String currency) {
        return get(orderUrl + "/api/v1/products?currency=" + currency);
    }

    ApiResponse hostingerWebhook(String json) {
        return post(orderUrl + "/api/v1/webhooks/hostinger", json);
    }

    ApiResponse restock(String sku, int quantity) {
        return post(inventoryUrl + "/api/v1/stock/" + sku + "/restock", "{\"quantity\":" + quantity + "}");
    }

    int stockOf(String sku) {
        JsonNode stock = get(inventoryUrl + "/api/v1/stock").body();
        for (JsonNode item : stock) {
            if (sku.equals(item.get("sku").stringValue())) {
                return item.get("available").intValue();
            }
        }
        throw new IllegalStateException("No stock entry for " + sku);
    }

    String awaitFinalStatus(String orderId) {
        return await().atMost(TIMEOUT).pollInterval(Duration.ofMillis(100))
                .until(() -> order(orderId).body().get("status").stringValue(), status -> !"PENDING".equals(status));
    }

    String placeAndAwait(String json) {
        ApiResponse accepted = placeOrder(json);
        return awaitFinalStatus(accepted.body().get("id").stringValue());
    }

    private ApiResponse send(HttpRequest.Builder request) {
        try {
            HttpResponse<String> response = client.send(request.timeout(TIMEOUT).build(), HttpResponse.BodyHandlers.ofString());
            JsonNode body = response.body().isBlank() ? null : MAPPER.readTree(response.body());
            return new ApiResponse(response.statusCode(), body);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
