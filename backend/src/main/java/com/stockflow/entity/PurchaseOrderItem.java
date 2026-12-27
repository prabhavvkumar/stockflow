package com.stockflow.entity;

import com.stockflow.exception.ReceiptExceedsOrderException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "purchase_order_items")
public class PurchaseOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false, updatable = false)
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private int receivedQuantity;

    // The price agreed for this order. Later price changes do not affect it.
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    protected PurchaseOrderItem() {
    }

    PurchaseOrderItem(PurchaseOrder purchaseOrder, Product product, int quantity, BigDecimal unitPrice) {
        this.purchaseOrder = purchaseOrder;
        this.product = product;
        update(quantity, unitPrice);
    }

    final void update(int quantity, BigDecimal unitPrice) {
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public void receive(int received) {
        if (received > getOutstandingQuantity()) {
            throw new ReceiptExceedsOrderException(product.getName(), getOutstandingQuantity());
        }
        receivedQuantity += received;
    }

    public int getOutstandingQuantity() {
        return quantity - receivedQuantity;
    }

    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public int getReceivedQuantity() {
        return receivedQuantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }
}
