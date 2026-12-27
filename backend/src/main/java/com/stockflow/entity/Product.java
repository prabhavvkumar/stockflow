package com.stockflow.entity;

import com.stockflow.exception.InsufficientStockException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 50)
    private String category;

    // BigDecimal stores money exactly. double does not.
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal sellingPrice;

    @Column(nullable = false)
    private int quantityInStock;

    @Column(nullable = false)
    private int reorderLevel;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    // Optimistic locking: an update fails if someone else changed the row first.
    @Version
    private long version;

    // Hibernate needs an empty constructor to build objects from table rows.
    protected Product() {
    }

    public Product(String sku, String name, String description, String category,
            BigDecimal purchasePrice, BigDecimal sellingPrice, int reorderLevel) {
        this.active = true;
        this.createdAt = Instant.now();
        update(sku, name, description, category, purchasePrice, sellingPrice, reorderLevel);
    }

    public final void update(String sku, String name, String description, String category,
            BigDecimal purchasePrice, BigDecimal sellingPrice, int reorderLevel) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.category = category;
        this.purchasePrice = purchasePrice;
        this.sellingPrice = sellingPrice;
        this.reorderLevel = reorderLevel;
        this.updatedAt = Instant.now();
    }

    // There is no setQuantityInStock, so nobody can overwrite the stock by mistake.
    // Only StockService calls these two methods, because it also records the movement.
    public void addStock(int quantity) {
        quantityInStock = Math.addExact(quantityInStock, quantity);
        updatedAt = Instant.now();
    }

    public void removeStock(int quantity) {
        if (quantity > quantityInStock) {
            throw new InsufficientStockException(name, quantityInStock);
        }
        quantityInStock -= quantity;
        updatedAt = Instant.now();
    }

    public boolean isLowOnStock() {
        return quantityInStock <= reorderLevel;
    }

    public void setActive(boolean active) {
        this.active = active;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice;
    }

    public int getQuantityInStock() {
        return quantityInStock;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public boolean isActive() {
        return active;
    }
}
