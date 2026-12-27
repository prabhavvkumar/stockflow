package com.stockflow.controller;

import com.stockflow.dto.AdjustStockRequest;
import com.stockflow.dto.PageResponse;
import com.stockflow.dto.StockLevelResponse;
import com.stockflow.dto.StockMovementResponse;
import com.stockflow.service.InventoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public PageResponse<StockLevelResponse> list(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return inventoryService.listStock(page, size);
    }

    @GetMapping("/low-stock")
    public List<StockLevelResponse> listLowStock() {
        return inventoryService.listLowStock();
    }

    @PostMapping("/{productId}/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    public StockMovementResponse adjust(@PathVariable Long productId,
            @Valid @RequestBody AdjustStockRequest request, @AuthenticationPrincipal Jwt token) {
        return inventoryService.adjust(productId, request, Long.valueOf(token.getSubject()));
    }
}
