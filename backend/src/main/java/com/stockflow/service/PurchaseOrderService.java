package com.stockflow.service;

import com.stockflow.dto.OrderItemRequest;
import com.stockflow.dto.PageResponse;
import com.stockflow.dto.PurchaseOrderRequest;
import com.stockflow.dto.PurchaseOrderResponse;
import com.stockflow.dto.PurchaseOrderSummary;
import com.stockflow.entity.OrderStatus;
import com.stockflow.entity.Product;
import com.stockflow.entity.PurchaseOrder;
import com.stockflow.entity.PurchaseOrderItem;
import com.stockflow.entity.Supplier;
import com.stockflow.exception.InvalidOrderStateException;
import com.stockflow.exception.InvalidRequestException;
import com.stockflow.exception.NotFoundException;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.PurchaseOrderRepository;
import com.stockflow.repository.SupplierRepository;
import com.stockflow.repository.UserRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository orderRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public PurchaseOrderService(PurchaseOrderRepository orderRepository, SupplierRepository supplierRepository,
            ProductRepository productRepository, UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderSummary> list(OrderStatus status, Long supplierId, int page, int size) {
        return PageResponse.from(orderRepository
                .search(status, supplierId, Paging.newestFirst(page, size))
                .map(PurchaseOrderSummary::from));
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse get(Long id) {
        return PurchaseOrderResponse.from(findOrder(id));
    }

    @Transactional
    public PurchaseOrderResponse create(PurchaseOrderRequest request, Long userId) {
        PurchaseOrder order = new PurchaseOrder(findActiveSupplier(request.supplierId()),
                request.expectedDeliveryDate(), userRepository.getReferenceById(userId));
        setItems(order, request.items());
        return PurchaseOrderResponse.from(orderRepository.saveAndFlush(order));
    }

    @Transactional
    public PurchaseOrderResponse update(Long id, PurchaseOrderRequest request) {
        PurchaseOrder order = findOrder(id);
        if (order.getStatus() != OrderStatus.DRAFT) {
            throw new InvalidOrderStateException("Only a draft order can be edited");
        }
        order.updateDetails(findActiveSupplier(request.supplierId()), request.expectedDeliveryDate());
        setItems(order, request.items());
        return PurchaseOrderResponse.from(orderRepository.saveAndFlush(order));
    }

    @Transactional
    public PurchaseOrderResponse changeStatus(Long id, OrderStatus status) {
        PurchaseOrder order = findOrder(id);
        switch (status) {
            case PLACED -> place(order);
            case CANCELLED -> order.cancel();
            default -> throw new InvalidRequestException("The status can only be set to PLACED or CANCELLED");
        }
        // Flush now, so the response contains the new version.
        return PurchaseOrderResponse.from(orderRepository.saveAndFlush(order));
    }

    private void place(PurchaseOrder order) {
        // Something may have been deactivated since the draft was written.
        if (!order.getSupplier().isActive()) {
            throw new InvalidOrderStateException("The supplier is no longer active");
        }
        order.getItems().stream()
                .map(PurchaseOrderItem::getProduct)
                .filter(product -> !product.isActive())
                .findFirst()
                .ifPresent(product -> {
                    throw new InvalidOrderStateException(product.getName() + " is no longer active");
                });
        order.place(LocalDate.now());
    }

    private void setItems(PurchaseOrder order, List<OrderItemRequest> lines) {
        Set<Long> productIds = lines.stream().map(OrderItemRequest::productId).collect(Collectors.toSet());
        if (productIds.size() < lines.size()) {
            throw new InvalidRequestException("A product can appear only once in an order");
        }
        // One query for all products, instead of one query per line.
        Map<Long, Product> products = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        order.removeItemsExcept(productIds);
        for (OrderItemRequest line : lines) {
            Product product = products.get(line.productId());
            if (product == null || !product.isActive()) {
                throw new InvalidRequestException("Product " + line.productId() + " does not exist or is not active");
            }
            order.setItem(product, line.quantity(), line.unitPrice());
        }
    }

    private Supplier findActiveSupplier(Long id) {
        return supplierRepository.findById(id)
                .filter(Supplier::isActive)
                .orElseThrow(() -> new InvalidRequestException("The supplier does not exist or is not active"));
    }

    private PurchaseOrder findOrder(Long id) {
        return orderRepository.findWithItems(id).orElseThrow(() -> new NotFoundException("Purchase order"));
    }
}
