package com.stockflow.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummary(long totalProducts, long totalSuppliers, long totalPurchaseOrders,
        long pendingPurchaseOrders, long lowStockProducts, BigDecimal inventoryValue,
        List<StockMovementResponse> recentMovements) {
}
