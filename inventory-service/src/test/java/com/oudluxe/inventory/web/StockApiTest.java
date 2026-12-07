package com.oudluxe.inventory.web;

import com.oudluxe.inventory.TestFixtures.RecordingEventPublisher;
import com.oudluxe.inventory.application.StockEvents;
import com.oudluxe.inventory.application.StockService;
import com.oudluxe.inventory.infrastructure.InMemoryStockRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.ZoneOffset;

import static com.oudluxe.inventory.TestFixtures.NOW;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StockApiTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        StockService service = new StockService(new InMemoryStockRepository(), new RecordingEventPublisher(),
                new StockEvents(Clock.fixed(NOW, ZoneOffset.UTC)));
        mvc = MockMvcBuilders.standaloneSetup(new StockController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private org.springframework.test.web.servlet.ResultActions restock(String sku, String body) throws Exception {
        return mvc.perform(post("/api/v1/stock/" + sku + "/restock").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void listsSeededStock() throws Exception {
        mvc.perform(get("/api/v1/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].sku").value("OUD-AMBER"))
                .andExpect(jsonPath("$[0].available").value(20))
                .andExpect(jsonPath("$[0].lowStockThreshold").value(5))
                .andExpect(jsonPath("$[3].sku").value("CAR-OUD"))
                .andExpect(jsonPath("$[3].available").value(1));
    }

    @Test
    void restockReturnsTheUpdatedLevel() throws Exception {
        restock("ROSE-TAIF", "{\"quantity\":10}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("ROSE-TAIF"))
                .andExpect(jsonPath("$.available").value(16))
                .andExpect(jsonPath("$.lowStockThreshold").value(5));
    }

    @Test
    void restockOfUnknownSkuReturns404() throws Exception {
        restock("NOPE", "{\"quantity\":10}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("SKU_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Unknown SKU NOPE"));
    }

    @Test
    void restockOfZeroReturns400() throws Exception {
        restock("ROSE-TAIF", "{\"quantity\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void restockOfNegativeReturns400() throws Exception {
        restock("ROSE-TAIF", "{\"quantity\":-4}").andExpect(status().isBadRequest());
    }

    @Test
    void restockWithoutQuantityReturns400() throws Exception {
        restock("ROSE-TAIF", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void restockWithMalformedBodyReturns400() throws Exception {
        restock("ROSE-TAIF", "nope")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }
}
