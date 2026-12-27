package com.stockflow.service;

import com.stockflow.dto.AdjustStockRequest;
import com.stockflow.dto.PageResponse;
import com.stockflow.dto.StockLevelResponse;
import com.stockflow.dto.StockMovementResponse;
import com.stockflow.entity.MovementType;
import com.stockflow.entity.Product;
import com.stockflow.exception.InvalidRequestException;
import com.stockflow.exception.NotFoundException;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.UserRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockMovementRepository movementRepository;
    private final UserRepository userRepository;
    private final StockService stockService;

    public InventoryService(ProductRepository productRepository, StockMovementRepository movementRepository,
            UserRepository userRepository, StockService stockService) {
        this.productRepository = productRepository;
        this.movementRepository = movementRepository;
        this.userRepository = userRepository;
        this.stockService = stockService;
    }

    @Transactional(readOnly = true)
    public PageResponse<StockLevelResponse> listStock(int page, int size) {
        return PageResponse.from(productRepository
                .findByActiveTrue(Paging.of(page, size, Sort.by("name", "id")))
                .map(StockLevelResponse::from));
    }

    @Transactional(readOnly = true)
    public List<StockLevelResponse> listLowStock() {
        return productRepository.findLowOnStock().stream().map(StockLevelResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> listMovements(
            Long productId, MovementType type, int page, int size) {
        return PageResponse.from(movementRepository
                .search(productId, type, Paging.newestFirst(page, size))
                .map(StockMovementResponse::from));
    }

    @Transactional
    public StockMovementResponse adjust(Long productId, AdjustStockRequest request, Long userId) {
        if (request.type() == MovementType.PURCHASE_RECEIPT) {
            throw new InvalidRequestException("Goods from an order must be received on the order");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product"));
        return StockMovementResponse.from(stockService.changeStock(product, request.type(), request.quantity(),
                null, userRepository.getReferenceById(userId), request.remarks().trim()));
    }
}
