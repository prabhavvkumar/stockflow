package com.stockflow.dto;

import com.stockflow.entity.MovementType;
import com.stockflow.entity.PurchaseOrder;
import com.stockflow.entity.StockMovement;
import java.time.Instant;

public record StockMovementResponse(Long id, Long productId, String productName, MovementType type, int quantity,
        int previousQuantity, int newQuantity, Long purchaseOrderId, String orderNumber, String remarks,
        String createdByName, Instant createdAt) {

    public static StockMovementResponse from(StockMovement movement) {
        PurchaseOrder order = movement.getPurchaseOrder();
        return new StockMovementResponse(movement.getId(), movement.getProduct().getId(),
                movement.getProduct().getName(), movement.getType(), movement.getQuantity(),
                movement.getPreviousQuantity(), movement.getNewQuantity(),
                order == null ? null : order.getId(), order == null ? null : order.getOrderNumber(),
                movement.getRemarks(), movement.getCreatedBy().getFullName(), movement.getCreatedAt());
    }
}
