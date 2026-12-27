package com.stockflow.service;

import com.stockflow.dto.DashboardSummary;
import com.stockflow.dto.MonthlyPurchases;
import com.stockflow.dto.StockMovementResponse;
import com.stockflow.entity.OrderStatus;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.PurchaseOrderRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.SupplierRepository;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final int RECENT_MOVEMENTS = 5;
    private static final int MAX_MONTHS = 24;

    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository orderRepository;
    private final StockMovementRepository movementRepository;

    public DashboardService(ProductRepository productRepository, SupplierRepository supplierRepository,
            PurchaseOrderRepository orderRepository, StockMovementRepository movementRepository) {
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.orderRepository = orderRepository;
        this.movementRepository = movementRepository;
    }

    // MySQL does the counting and adding, so we do not load every row into Java.
    @Transactional(readOnly = true)
    public DashboardSummary getSummary() {
        List<StockMovementResponse> recentMovements = movementRepository
                .search(null, null, Paging.newestFirst(0, RECENT_MOVEMENTS))
                .map(StockMovementResponse::from)
                .getContent();
        return new DashboardSummary(
                productRepository.countByActiveTrue(),
                supplierRepository.countByActiveTrue(),
                orderRepository.count(),
                orderRepository.countByStatusIn(List.of(OrderStatus.PLACED, OrderStatus.PARTIALLY_RECEIVED)),
                productRepository.countLowOnStock(),
                productRepository.calculateInventoryValue(),
                recentMovements);
    }

    // The query returns only months that have orders. We add the empty months with zero.
    @Transactional(readOnly = true)
    public List<MonthlyPurchases> getMonthlyPurchases(int months) {
        int count = Math.min(Math.max(months, 1), MAX_MONTHS);
        YearMonth first = YearMonth.now().minusMonths(count - 1L);

        Map<YearMonth, MonthlyPurchases> found = orderRepository.sumByMonth(first.atDay(1)).stream()
                .collect(Collectors.toMap(row -> YearMonth.of(row.year(), row.month()), Function.identity()));

        return IntStream.range(0, count)
                .mapToObj(first::plusMonths)
                .map(month -> found.getOrDefault(month,
                        new MonthlyPurchases(month.getYear(), month.getMonthValue(), 0, BigDecimal.ZERO)))
                .toList();
    }
}
