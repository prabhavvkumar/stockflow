package com.stockflow.dto;

import com.stockflow.entity.Product;

public record StockLevelResponse(Long productId, String sku, String name, String category,
        int quantityInStock, int reorderLevel, boolean lowOnStock) {

    public static StockLevelResponse from(Product product) {
        return new StockLevelResponse(product.getId(), product.getSku(), product.getName(),
                product.getCategory(), product.getQuantityInStock(), product.getReorderLevel(),
                product.isLowOnStock());
    }
}
