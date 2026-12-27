package com.stockflow.repository;

import com.stockflow.dto.MonthlyPurchases;
import com.stockflow.entity.OrderStatus;
import com.stockflow.entity.PurchaseOrder;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    // JOIN FETCH loads the order, its items and their products in one query.
    // Without it, each item would run another query for its product: the N+1 problem.
    @Query("""
            SELECT o FROM PurchaseOrder o
            JOIN FETCH o.supplier
            JOIN FETCH o.createdBy
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.product
            WHERE o.id = :id
            """)
    Optional<PurchaseOrder> findWithItems(@Param("id") Long id);

    // EntityGraph loads the suppliers together with the orders, for the same reason.
    @EntityGraph(attributePaths = "supplier")
    @Query("""
            SELECT o FROM PurchaseOrder o
            WHERE (:status IS NULL OR o.status = :status)
              AND (:supplierId IS NULL OR o.supplier.id = :supplierId)
            """)
    Page<PurchaseOrder> search(
            @Param("status") OrderStatus status, @Param("supplierId") Long supplierId, Pageable pageable);

    long countByStatusIn(List<OrderStatus> statuses);

    @Query("""
            SELECT new com.stockflow.dto.MonthlyPurchases(
                YEAR(o.orderDate), MONTH(o.orderDate), COUNT(o), SUM(o.totalAmount))
            FROM PurchaseOrder o
            WHERE o.orderDate >= :from AND o.status <> OrderStatus.CANCELLED
            GROUP BY YEAR(o.orderDate), MONTH(o.orderDate)
            """)
    List<MonthlyPurchases> sumByMonth(@Param("from") LocalDate from);
}
