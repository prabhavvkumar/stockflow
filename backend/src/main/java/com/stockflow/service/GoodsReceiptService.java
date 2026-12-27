package com.stockflow.service;

import com.stockflow.dto.PurchaseOrderResponse;
import com.stockflow.dto.ReceiveGoodsRequest;
import com.stockflow.entity.MovementType;
import com.stockflow.entity.PurchaseOrder;
import com.stockflow.entity.PurchaseOrderItem;
import com.stockflow.entity.User;
import com.stockflow.exception.InvalidOrderStateException;
import com.stockflow.exception.InvalidRequestException;
import com.stockflow.exception.NotFoundException;
import com.stockflow.exception.OrderChangedException;
import com.stockflow.repository.PurchaseOrderRepository;
import com.stockflow.repository.UserRepository;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GoodsReceiptService {

    private final PurchaseOrderRepository orderRepository;
    private final UserRepository userRepository;
    private final StockService stockService;

    public GoodsReceiptService(PurchaseOrderRepository orderRepository, UserRepository userRepository,
            StockService stockService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.stockService = stockService;
    }

    // One transaction: the order, the stock and the history all change, or nothing does.
    // Any exception below makes Spring roll everything back.
    @Transactional
    public PurchaseOrderResponse receive(Long orderId, ReceiveGoodsRequest request, Long userId) {
        PurchaseOrder order = orderRepository.findWithItems(orderId)
                .orElseThrow(() -> new NotFoundException("Purchase order"));

        // A double click sends the same version twice. The second request is stopped here.
        if (order.getVersion() != request.version()) {
            throw new OrderChangedException();
        }
        if (!order.canReceiveGoods()) {
            throw new InvalidOrderStateException("Goods cannot be received for an order that is " + order.getStatus());
        }

        User user = userRepository.getReferenceById(userId);
        Map<Long, PurchaseOrderItem> items = order.getItems().stream()
                .collect(Collectors.toMap(PurchaseOrderItem::getId, Function.identity()));

        for (ReceiveGoodsRequest.Line line : request.items()) {
            // remove() instead of get(), so the same item cannot appear twice in one request.
            PurchaseOrderItem item = items.remove(line.itemId());
            if (item == null) {
                throw new InvalidRequestException(
                        "Item " + line.itemId() + " is not in this order or is listed twice");
            }
            item.receive(line.quantity());
            stockService.changeStock(item.getProduct(), MovementType.PURCHASE_RECEIPT, line.quantity(),
                    order, user, null);
        }

        order.updateStatusAfterReceipt();
        return PurchaseOrderResponse.from(orderRepository.saveAndFlush(order));
    }
}
