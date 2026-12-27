package com.stockflow.service;

import com.stockflow.entity.MovementType;
import com.stockflow.entity.Product;
import com.stockflow.entity.PurchaseOrder;
import com.stockflow.entity.StockMovement;
import com.stockflow.entity.User;
import com.stockflow.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// The only class that changes stock. Every change also saves a movement,
// so the stock number and its history always agree.
@Service
public class StockService {

    private final StockMovementRepository movementRepository;

    public StockService(StockMovementRepository movementRepository) {
        this.movementRepository = movementRepository;
    }

    // MANDATORY: the caller must already have a transaction, because its own changes belong with ours.
    @Transactional(propagation = Propagation.MANDATORY)
    public StockMovement changeStock(Product product, MovementType type, int quantity,
            PurchaseOrder order, User user, String remarks) {
        int previousQuantity = product.getQuantityInStock();
        switch (type) {
            case PURCHASE_RECEIPT, STOCK_IN -> product.addStock(quantity);
            case STOCK_OUT -> product.removeStock(quantity);
        }
        return movementRepository.save(new StockMovement(product, order, user, type, quantity,
                previousQuantity, product.getQuantityInStock(), remarks));
    }
}
