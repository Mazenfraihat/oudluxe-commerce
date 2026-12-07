package com.oudluxe.inventory.web;

import com.oudluxe.inventory.application.StockService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public List<StockItemResponse> list() {
        return stockService.findAll().stream().map(StockItemResponse::from).toList();
    }

    @PostMapping("/{sku}/restock")
    public StockItemResponse restock(@PathVariable String sku, @Valid @RequestBody RestockRequest request) {
        return StockItemResponse.from(stockService.restock(sku, request.quantity()));
    }
}
