package com.stockflow.repository;

import com.stockflow.entity.Product;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    // A filter that is null is ignored.
    @Query("""
            SELECT p FROM Product p
            WHERE (:search IS NULL OR p.name LIKE CONCAT('%', :search, '%') OR p.sku LIKE CONCAT('%', :search, '%'))
              AND (:category IS NULL OR p.category = :category)
              AND (:active IS NULL OR p.active = :active)
            """)
    Page<Product> search(@Param("search") String search, @Param("category") String category,
            @Param("active") Boolean active, Pageable pageable);

    @Query("SELECT DISTINCT p.category FROM Product p ORDER BY p.category")
    List<String> findCategories();

    Page<Product> findByActiveTrue(Pageable pageable);

    // Products that need a reorder most come first.
    @Query("""
            SELECT p FROM Product p
            WHERE p.active = TRUE AND p.quantityInStock <= p.reorderLevel
            ORDER BY p.quantityInStock - p.reorderLevel, p.name
            """)
    List<Product> findLowOnStock();

    @Query("SELECT COUNT(p) FROM Product p WHERE p.active = TRUE AND p.quantityInStock <= p.reorderLevel")
    long countLowOnStock();

    long countByActiveTrue();

    // COALESCE gives 0 instead of null when there are no products.
    @Query("SELECT COALESCE(SUM(p.purchasePrice * p.quantityInStock), 0) FROM Product p")
    BigDecimal calculateInventoryValue();
}
