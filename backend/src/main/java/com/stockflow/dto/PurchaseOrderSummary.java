package com.stockflow.dto;

import com.stockflow.entity.OrderStatus;
import com.stockflow.entity.PurchaseOrder;
import java.math.BigDecimal;
import java.time.LocalDate;

// One row in the order list. Items are left out, because the list does not show them.
public record PurchaseOrderSummary(Long id, String orderNumber, String supplierName, OrderStatus status,
        LocalDate orderDate, LocalDate expectedDeliveryDate, BigDecimal totalAmount) {

    public static PurchaseOrderSummary from(PurchaseOrder order) {
        return new PurchaseOrderSummary(order.getId(), order.getOrderNumber(), order.getSupplier().getName(),
                order.getStatus(), order.getOrderDate(), order.getExpectedDeliveryDate(), order.getTotalAmount());
    }
}
