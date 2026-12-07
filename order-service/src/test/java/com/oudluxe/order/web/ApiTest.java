package com.oudluxe.order.web;

import com.oudluxe.order.application.CatalogService;
import com.oudluxe.order.application.ListedProduct;
import com.oudluxe.order.application.OrderService;
import com.oudluxe.order.application.PlaceOrderCommand;
import com.oudluxe.order.application.ProductListing;
import com.oudluxe.order.TestFixtures;
import com.oudluxe.order.domain.CurrencyCode;
import com.oudluxe.order.domain.InvalidOrderException;
import com.oudluxe.order.domain.Money;
import com.oudluxe.order.domain.Order;
import com.oudluxe.order.domain.OrderNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiTest {

    private OrderService orderService;
    private CatalogService catalogService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        orderService = Mockito.mock(OrderService.class);
        catalogService = Mockito.mock(CatalogService.class);
        mvc = MockMvcBuilders
                .standaloneSetup(new OrderController(orderService), new ProductController(catalogService),
                        new HostingerWebhookController(new HostingerWebhookAdapter(), orderService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private String order(String email, String items) {
        return """
                {"customerEmail":"%s","channel":"ONLINE","items":%s}""".formatted(email, items);
    }

    private void post400(String body, String code) throws Exception {
        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.message").isNotEmpty());
        verify(orderService, never()).placeOrder(any());
    }

    @Test
    void postOrderReturns202WithLocationAndPendingOrder() throws Exception {
        Order pending = TestFixtures.pendingOrder();
        when(orderService.placeOrder(any())).thenReturn(pending);

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(order("layla@example.com", "[{\"sku\":\"OUD-AMBER\",\"quantity\":2}]")))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", "/api/v1/orders/" + pending.id()))
                .andExpect(jsonPath("$.id").value(pending.id().toString()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalUsd").value(70.00))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.items[0].sku").value("OUD-AMBER"));
    }

    @Test
    void currencyDefaultsToUsdInTheCommand() throws Exception {
        when(orderService.placeOrder(any())).thenReturn(TestFixtures.pendingOrder());

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content(order("layla@example.com", "[{\"sku\":\"OUD-AMBER\",\"quantity\":2}]")));

        ArgumentCaptor<PlaceOrderCommand> captor = ArgumentCaptor.forClass(PlaceOrderCommand.class);
        verify(orderService).placeOrder(captor.capture());
        assertThat(captor.getValue().currency()).isEqualTo(CurrencyCode.USD);
    }

    @Test
    void emptyItemsReturns400() throws Exception {
        post400(order("layla@example.com", "[]"), "VALIDATION_ERROR");
    }

    @Test
    void missingItemsReturns400() throws Exception {
        post400("{\"customerEmail\":\"layla@example.com\",\"channel\":\"ONLINE\"}", "VALIDATION_ERROR");
    }

    @Test
    void quantityZeroReturns400() throws Exception {
        post400(order("layla@example.com", "[{\"sku\":\"OUD-AMBER\",\"quantity\":0}]"), "VALIDATION_ERROR");
    }

    @Test
    void invalidEmailReturns400() throws Exception {
        post400(order("not-an-email", "[{\"sku\":\"OUD-AMBER\",\"quantity\":1}]"), "VALIDATION_ERROR");
    }

    @Test
    void unknownChannelReturns400() throws Exception {
        post400("{\"customerEmail\":\"a@b.co\",\"channel\":\"FAX\",\"items\":[{\"sku\":\"OUD-AMBER\",\"quantity\":1}]}",
                "MALFORMED_REQUEST");
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        post400("{not json", "MALFORMED_REQUEST");
    }

    @Test
    void domainRejectionReturns400WithMessage() throws Exception {
        when(orderService.placeOrder(any())).thenThrow(new InvalidOrderException("Wholesale orders require at least 12 units"));

        mvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(order("layla@example.com", "[{\"sku\":\"MUSK-WHITE\",\"quantity\":11}]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ORDER"))
                .andExpect(jsonPath("$.message").value("Wholesale orders require at least 12 units"));
    }

    @Test
    void getOrderReturnsTheOrder() throws Exception {
        Order order = TestFixtures.pendingOrder().confirm();
        when(orderService.getOrder(order.id())).thenReturn(order);

        mvc.perform(get("/api/v1/orders/" + order.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.total").value(70.00));
    }

    @Test
    void getUnknownOrderReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(orderService.getOrder(id)).thenThrow(new OrderNotFoundException(id));

        mvc.perform(get("/api/v1/orders/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Order " + id + " not found"));
    }

    @Test
    void getOrderWithNonUuidIdReturns400() throws Exception {
        mvc.perform(get("/api/v1/orders/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void productsAreListedInTheRequestedCurrency() throws Exception {
        when(catalogService.list(CurrencyCode.JOD)).thenReturn(new ProductListing(CurrencyCode.JOD, true,
                List.of(new ListedProduct("OUD-AMBER", "Amber Oud", Money.of("35.00"), Money.of("24.82")))));

        mvc.perform(get("/api/v1/products").param("currency", "JOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("JOD"))
                .andExpect(jsonPath("$.ratesAvailable").value(true))
                .andExpect(jsonPath("$.products[0].priceUsd").value(35.00))
                .andExpect(jsonPath("$.products[0].price").value(24.82));
    }

    @Test
    void productsDefaultToUsd() throws Exception {
        when(catalogService.list(CurrencyCode.USD)).thenReturn(new ProductListing(CurrencyCode.USD, true, List.of()));

        mvc.perform(get("/api/v1/products")).andExpect(status().isOk()).andExpect(jsonPath("$.currency").value("USD"));
    }

    @Test
    void unsupportedCurrencyReturns400() throws Exception {
        mvc.perform(get("/api/v1/products").param("currency", "EUR"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void hostingerWebhookCreatesAnOrder() throws Exception {
        when(orderService.placeOrder(any())).thenReturn(TestFixtures.pendingOrder());
        String body = """
                {"type":"order.created","data":{"id":"hst-1001","customer":{"email":"nour@example.com","name":"Nour"},
                 "line_items":[{"sku":"MUSK-WHITE","quantity":3}]}}""";

        mvc.perform(post("/api/v1/webhooks/hostinger").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));

        ArgumentCaptor<PlaceOrderCommand> captor = ArgumentCaptor.forClass(PlaceOrderCommand.class);
        verify(orderService).placeOrder(captor.capture());
        assertThat(captor.getValue().customerEmail()).isEqualTo("nour@example.com");
        assertThat(captor.getValue().lines()).containsExactly(new PlaceOrderCommand.Line("MUSK-WHITE", 3));
    }

    @Test
    void hostingerWebhookWithoutLineItemsReturns400() throws Exception {
        String body = """
                {"type":"order.created","data":{"id":"hst-1","customer":{"email":"nour@example.com"}}}""";

        mvc.perform(post("/api/v1/webhooks/hostinger").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
