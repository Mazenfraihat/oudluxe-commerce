package com.oudluxe.acceptance;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

final class FrankfurterStub implements AutoCloseable {

    static final String RATES = """
            [{"date":"2026-12-06","base":"USD","quote":"AED","rate":3.6725},
             {"date":"2026-12-06","base":"USD","quote":"JOD","rate":0.709}]""";

    private final HttpServer server;
    private volatile boolean available;

    FrankfurterStub(boolean available) {
        this.available = available;
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/v2/rates", exchange -> {
            byte[] body = (this.available ? RATES : "{\"message\":\"unavailable\"}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(this.available ? 200 : 503, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    String baseUrl() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
