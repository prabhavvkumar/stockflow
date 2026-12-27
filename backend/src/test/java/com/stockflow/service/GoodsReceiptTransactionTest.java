package com.stockflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.stockflow.dto.ReceiveGoodsRequest;
import com.stockflow.entity.Product;
import com.stockflow.entity.PurchaseOrder;
import com.stockflow.entity.Role;
import com.stockflow.entity.Supplier;
import com.stockflow.entity.User;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.PurchaseOrderRepository;
import com.stockflow.repository.StockMovementRepository;
import com.stockflow.repository.SupplierRepository;
import com.stockflow.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// Proves that a receipt is all or nothing.
// The test itself is not @Transactional, so the service really commits or rolls back.
@SpringBootTest
@ActiveProfiles("test")
class GoodsReceiptTransactionTest {

    @Autowired
    private GoodsReceiptService goodsReceiptService;
    @Autowired
    private PurchaseOrderRepository orderRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    // Replaces the real history table, so we can make it fail.
    @MockitoBean
    private StockMovementRepository movementRepository;

    private User user;
    private Supplier supplier;
    private Product product;
    private PurchaseOrder order;

    @BeforeEach
    void createPlacedOrder() {
        user = userRepository.save(new User("Test User", "receipt-test@example.com", "hash", Role.STAFF));
        supplier = supplierRepository.save(new Supplier("Receipt Test Supplier", null, null, null));
        product = productRepository.save(
                new Product("RECEIPT-TEST", "Keyboard", null, "Test", BigDecimal.ONE, BigDecimal.TEN, 0));
        order = new PurchaseOrder(supplier, null, user);
        order.setItem(product, 100, BigDecimal.ONE);
        order.place(LocalDate.now());
        order = orderRepository.save(order);
    }

    @AfterEach
    void deleteTestData() {
        orderRepository.delete(order);
        productRepository.delete(product);
        supplierRepository.delete(supplier);
        userRepository.delete(user);
    }

    @Test
    void ifHistoryCannotBeSavedTheStockChangeIsUndoneToo() {
        when(movementRepository.save(any())).thenAnswer(call -> {
            // Send the stock change to MySQL first, so there is really something to undo.
            productRepository.flush();
            assertThat(readStock()).isEqualTo(60);
            throw new IllegalStateException("History table is broken");
        });
        ReceiveGoodsRequest request = new ReceiveGoodsRequest(order.getVersion(),
                List.of(new ReceiveGoodsRequest.Line(order.getItems().get(0).getId(), 60)));

        assertThatThrownBy(() -> goodsReceiptService.receive(order.getId(), request, user.getId()))
                .hasMessage("History table is broken");

        assertThat(readStock()).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT received_quantity FROM purchase_order_items WHERE purchase_order_id = ?",
                Integer.class, order.getId())).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM purchase_orders WHERE id = ?", String.class, order.getId()))
                .isEqualTo("PLACED");
    }

    private int readStock() {
        return jdbcTemplate.queryForObject(
                "SELECT quantity_in_stock FROM products WHERE id = ?", Integer.class, product.getId());
    }
}
