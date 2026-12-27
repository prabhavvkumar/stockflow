package com.stockflow.entity;

import com.stockflow.exception.InvalidOrderStateException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Many orders belong to one supplier. LAZY: load the supplier only when it is used.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false, updatable = false)
    private User createdBy;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    private LocalDate orderDate;

    private LocalDate expectedDeliveryDate;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // Every change sets this. So Hibernate always updates the order row and its version,
    // even when only the items changed.
    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    // mappedBy: the foreign key is in PurchaseOrderItem.
    // cascade: saving the order saves its items. orphanRemoval: a removed item is deleted.
    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<PurchaseOrderItem> items = new ArrayList<>();

    protected PurchaseOrder() {
    }

    public PurchaseOrder(Supplier supplier, LocalDate expectedDeliveryDate, User createdBy) {
        this.createdBy = createdBy;
        this.status = OrderStatus.DRAFT;
        this.totalAmount = BigDecimal.ZERO;
        this.createdAt = Instant.now();
        updateDetails(supplier, expectedDeliveryDate);
    }

    public final void updateDetails(Supplier supplier, LocalDate expectedDeliveryDate) {
        this.supplier = supplier;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.updatedAt = Instant.now();
    }

    // Adds the product, or updates its line if the order already has one.
    public void setItem(Product product, int quantity, BigDecimal unitPrice) {
        items.stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .ifPresentOrElse(
                        item -> item.update(quantity, unitPrice),
                        () -> items.add(new PurchaseOrderItem(this, product, quantity, unitPrice)));
        recalculateTotal();
    }

    public void removeItemsExcept(Set<Long> productIds) {
        items.removeIf(item -> !productIds.contains(item.getProduct().getId()));
        recalculateTotal();
    }

    public void place(LocalDate date) {
        changeStatus(OrderStatus.PLACED);
        orderDate = date;
    }

    public void cancel() {
        changeStatus(OrderStatus.CANCELLED);
    }

    // Call this after adding received quantities to the items.
    public void updateStatusAfterReceipt() {
        boolean complete = items.stream().allMatch(item -> item.getOutstandingQuantity() == 0);
        changeStatus(complete ? OrderStatus.RECEIVED : OrderStatus.PARTIALLY_RECEIVED);
    }

    public boolean canReceiveGoods() {
        return status.canChangeTo(OrderStatus.RECEIVED);
    }

    // The number people see. It is made from the id, so it is not stored twice.
    public String getOrderNumber() {
        return String.format("PO-%06d", id);
    }

    private void changeStatus(OrderStatus next) {
        if (!status.canChangeTo(next)) {
            throw new InvalidOrderStateException("An order cannot change from " + status + " to " + next);
        }
        status = next;
        updatedAt = Instant.now();
    }

    private void recalculateTotal() {
        totalAmount = items.stream()
                .map(PurchaseOrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public LocalDate getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public long getVersion() {
        return version;
    }

    public List<PurchaseOrderItem> getItems() {
        return items;
    }
}
