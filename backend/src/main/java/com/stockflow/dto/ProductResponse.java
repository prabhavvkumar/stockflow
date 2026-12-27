package com.stockflow.dto;

import com.stockflow.entity.Product;
import java.math.BigDecimal;

public record ProductResponse(Long id, String sku, String name, String description, String category,
        BigDecimal purchasePrice, BigDecimal sellingPrice, int quantityInStock, int reorderLevel,
        boolean lowOnStock, boolean active) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getSku(), product.getName(),
                product.getDescription(), product.getCategory(), product.getPurchasePrice(),
                product.getSellingPrice(), product.getQuantityInStock(), product.getReorderLevel(),
                product.isLowOnStock(), product.isActive());
    }
}
