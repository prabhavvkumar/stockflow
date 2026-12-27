package com.stockflow.dto;

import com.stockflow.entity.OrderStatus;
import com.stockflow.entity.PurchaseOrder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseOrderResponse(Long id, String orderNumber, SupplierResponse supplier, OrderStatus status,
        LocalDate orderDate, LocalDate expectedDeliveryDate, BigDecimal totalAmount, String createdByName,
        long version, List<OrderItemResponse> items) {

    public static PurchaseOrderResponse from(PurchaseOrder order) {
        return new PurchaseOrderResponse(order.getId(), order.getOrderNumber(),
                SupplierResponse.from(order.getSupplier()), order.getStatus(), order.getOrderDate(),
                order.getExpectedDeliveryDate(), order.getTotalAmount(), order.getCreatedBy().getFullName(),
                order.getVersion(), order.getItems().stream().map(OrderItemResponse::from).toList());
    }
}
