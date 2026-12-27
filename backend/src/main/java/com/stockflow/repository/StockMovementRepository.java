package com.stockflow.repository;

import com.stockflow.entity.MovementType;
import com.stockflow.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @EntityGraph(attributePaths = {"product", "purchaseOrder", "createdBy"})
    @Query("""
            SELECT m FROM StockMovement m
            WHERE (:productId IS NULL OR m.product.id = :productId)
              AND (:type IS NULL OR m.type = :type)
            """)
    Page<StockMovement> search(
            @Param("productId") Long productId, @Param("type") MovementType type, Pageable pageable);
}
