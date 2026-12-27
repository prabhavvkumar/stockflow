package com.stockflow.dto;

import com.stockflow.entity.PurchaseOrderItem;
import java.math.BigDecimal;

public record OrderItemResponse(Long id, Long productId, String sku, String productName, int quantity,
        int receivedQuantity, BigDecimal unitPrice, BigDecimal subtotal) {

    public static OrderItemResponse from(PurchaseOrderItem item) {
        return new OrderItemResponse(item.getId(), item.getProduct().getId(), item.getProduct().getSku(),
                item.getProduct().getName(), item.getQuantity(), item.getReceivedQuantity(),
                item.getUnitPrice(), item.getSubtotal());
    }
}
