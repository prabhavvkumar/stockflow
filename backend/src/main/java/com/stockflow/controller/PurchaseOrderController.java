package com.stockflow.controller;

import com.stockflow.dto.ChangeOrderStatusRequest;
import com.stockflow.dto.PageResponse;
import com.stockflow.dto.PurchaseOrderRequest;
import com.stockflow.dto.PurchaseOrderResponse;
import com.stockflow.dto.PurchaseOrderSummary;
import com.stockflow.dto.ReceiveGoodsRequest;
import com.stockflow.entity.OrderStatus;
import com.stockflow.service.GoodsReceiptService;
import com.stockflow.service.PurchaseOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService orderService;
    private final GoodsReceiptService goodsReceiptService;

    public PurchaseOrderController(PurchaseOrderService orderService, GoodsReceiptService goodsReceiptService) {
        this.orderService = orderService;
        this.goodsReceiptService = goodsReceiptService;
    }

    @GetMapping
    public PageResponse<PurchaseOrderSummary> list(@RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return orderService.list(status, supplierId, page, size);
    }

    @GetMapping("/{id}")
    public PurchaseOrderResponse get(@PathVariable Long id) {
        return orderService.get(id);
    }

    // The user comes from the token, never from the request body.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse create(@Valid @RequestBody PurchaseOrderRequest request,
            @AuthenticationPrincipal Jwt token) {
        return orderService.create(request, Long.valueOf(token.getSubject()));
    }

    @PutMapping("/{id}")
    public PurchaseOrderResponse update(@PathVariable Long id, @Valid @RequestBody PurchaseOrderRequest request) {
        return orderService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public PurchaseOrderResponse changeStatus(
            @PathVariable Long id, @Valid @RequestBody ChangeOrderStatusRequest request) {
        return orderService.changeStatus(id, request.status());
    }

    @PostMapping("/{id}/receipts")
    public PurchaseOrderResponse receive(@PathVariable Long id, @Valid @RequestBody ReceiveGoodsRequest request,
            @AuthenticationPrincipal Jwt token) {
        return goodsReceiptService.receive(id, request, Long.valueOf(token.getSubject()));
    }
}
