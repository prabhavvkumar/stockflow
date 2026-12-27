package com.stockflow.repository;

import com.stockflow.entity.Supplier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    @Query("""
            SELECT s FROM Supplier s
            WHERE (:search IS NULL OR s.name LIKE CONCAT('%', :search, '%'))
              AND (:active IS NULL OR s.active = :active)
            """)
    Page<Supplier> search(@Param("search") String search, @Param("active") Boolean active, Pageable pageable);

    long countByActiveTrue();
}
