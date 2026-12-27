package com.stockflow.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class PurchaseOrderApiTest extends ApiTest {

    private long supplier;
    private long keyboard;
    private long mouse;

    @BeforeEach
    void createCatalogue() throws Exception {
        supplier = createSupplier();
        keyboard = createProduct("KB-01");
        mouse = createProduct("MS-01");
    }

    @Test
    void theServerCalculatesTheTotalAndStockDoesNotChange() throws Exception {
        createOrder()
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                // 100 x 450.50 + 20 x 99.99
                .andExpect(jsonPath("$.totalAmount").value(47049.80))
                .andExpect(jsonPath("$.items[0].subtotal").value(45050.00))
                .andExpect(jsonPath("$.createdByName").value("Meera Das"));
        expectStock(keyboard, 0);
    }

    @Test
    void anOrderNeedsAnActiveSupplierActiveProductsAndNoRepeatedProduct() throws Exception {
        String line = "{\"productId\": %d, \"quantity\": 1, \"unitPrice\": 1}".formatted(keyboard);
        postAs(staff, "/api/purchase-orders", order(line + "," + line)).andExpect(status().isBadRequest());
        postAs(staff, "/api/purchase-orders", order("")).andExpect(status().isBadRequest());

        patchAs(admin, "/api/products/" + keyboard + "/active", "{\"active\": false}");
        postAs(staff, "/api/purchase-orders", order(line)).andExpect(status().isBadRequest());

        patchAs(admin, "/api/suppliers/" + supplier + "/active", "{\"active\": false}");
        postAs(staff, "/api/purchase-orders",
                order("{\"productId\": %d, \"quantity\": 1, \"unitPrice\": 1}".formatted(mouse)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aDraftCanBeEditedButAPlacedOrderCannot() throws Exception {
        long id = number(createOrder(), "$.id");
        long monitor = createProduct("MN-01");
        // Changes the keyboard line, removes the mouse and adds a monitor.
        String edited = order("""
                {"productId": %d, "quantity": 5, "unitPrice": 10}, {"productId": %d, "quantity": 1, "unitPrice": 7}
                """.formatted(keyboard, monitor));

        putAs(staff, "/api/purchase-orders/" + id, edited)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalAmount").value(57));

        changeStatus(id, "PLACED").andExpect(status().isOk()).andExpect(jsonPath("$.orderDate").isNotEmpty());
        putAs(staff, "/api/purchase-orders/" + id, edited).andExpect(status().isConflict());
    }

    @Test
    void onlyAnAdminCanPlaceAnOrder() throws Exception {
        long id = number(createOrder(), "$.id");

        patchAs(staff, "/api/purchase-orders/" + id + "/status", "{\"status\": \"PLACED\"}")
                .andExpect(status().isForbidden());
        changeStatus(id, "RECEIVED").andExpect(status().isBadRequest());
    }

    @Test
    void goodsArriveInTwoDeliveries() throws Exception {
        ResultActions placed = placeOrder();
        long id = number(placed, "$.id");
        long keyboardItem = number(placed, "$.items[0].id");
        long mouseItem = number(placed, "$.items[1].id");

        ResultActions first = receive(id, number(placed, "$.version"), line(keyboardItem, 60))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_RECEIVED"));
        expectStock(keyboard, 60);
        changeStatus(id, "CANCELLED").andExpect(status().isConflict());

        receive(id, number(first, "$.version"), line(keyboardItem, 40) + "," + line(mouseItem, 20))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEIVED"));
        expectStock(keyboard, 100);
        expectStock(mouse, 20);

        getAs(staff, "/api/stock-movements?type=PURCHASE_RECEIPT&productId=" + keyboard)
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].previousQuantity").value(60))
                .andExpect(jsonPath("$.items[0].newQuantity").value(100))
                .andExpect(jsonPath("$.items[0].purchaseOrderId").value(id));
    }

    @Test
    void aDoubleClickIsSavedOnlyOnce() throws Exception {
        ResultActions placed = placeOrder();
        long id = number(placed, "$.id");
        long version = number(placed, "$.version");
        String line = line(number(placed, "$.items[0].id"), 40);

        receive(id, version, line).andExpect(status().isOk());
        receive(id, version, line)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ORDER_CHANGED"));
        expectStock(keyboard, 40);
    }

    // Both deliveries leave the status at PARTIALLY_RECEIVED. The version must still go up.
    @Test
    void everyDeliveryIncreasesTheVersion() throws Exception {
        ResultActions placed = placeOrder();
        long id = number(placed, "$.id");
        String line = line(number(placed, "$.items[0].id"), 10);

        ResultActions first = receive(id, number(placed, "$.version"), line);
        ResultActions second = receive(id, number(first, "$.version"), line).andExpect(status().isOk());

        assertThat(number(second, "$.version"))
                .isGreaterThan(number(first, "$.version"));
    }

    @Test
    void invalidReceiptsAreRejected() throws Exception {
        ResultActions draft = createOrder();
        long id = number(draft, "$.id");
        long item = number(draft, "$.items[0].id");
        receive(id, number(draft, "$.version"), line(item, 1)).andExpect(status().isConflict());

        long version = number(changeStatus(id, "PLACED"), "$.version");
        receive(id, version, line(item, 101))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("RECEIPT_EXCEEDS_ORDER"));
        receive(id, version, line(item, 0)).andExpect(status().isBadRequest());
        receive(id, version, line(999999999, 1)).andExpect(status().isBadRequest());
    }

    @Test
    void stockCanBeAdjustedButNeverBelowZero() throws Exception {
        String url = "/api/inventory/" + mouse + "/adjustments";
        postAs(staff, url, "{\"type\": \"STOCK_IN\", \"quantity\": 11, \"remarks\": \"Opening stock\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.newQuantity").value(11));
        postAs(staff, url, "{\"type\": \"STOCK_OUT\", \"quantity\": 12, \"remarks\": \"Sold\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INSUFFICIENT_STOCK"));
        postAs(staff, url, "{\"type\": \"STOCK_OUT\", \"quantity\": 1, \"remarks\": \" \"}")
                .andExpect(status().isBadRequest());
        postAs(staff, url, "{\"type\": \"PURCHASE_RECEIPT\", \"quantity\": 1, \"remarks\": \"x\"}")
                .andExpect(status().isBadRequest());
        expectStock(mouse, 11);

        // The reorder level is 10. The keyboard has 0 and the mouse has 11.
        getAs(staff, "/api/inventory/low-stock")
                .andExpect(jsonPath("$[?(@.productId == " + keyboard + ")]").exists())
                .andExpect(jsonPath("$[?(@.productId == " + mouse + ")]").doesNotExist());
    }

    @Test
    void theDashboardCountsPlacedOrdersAndFillsEmptyMonths() throws Exception {
        String thisMonth = "$[?(@.month == " + YearMonth.now().getMonthValue() + ")].orderCount";
        long pendingBefore = number(getAs(staff, "/api/dashboard/summary"), "$.pendingPurchaseOrders");

        long id = number(placeOrder(), "$.id");
        createOrder();
        getAs(staff, "/api/dashboard/summary")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingPurchaseOrders").value(pendingBefore + 1));
        getAs(staff, "/api/dashboard/monthly-purchases?months=3")
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].orderCount").value(0))
                .andExpect(jsonPath(thisMonth).value(1));

        changeStatus(id, "CANCELLED").andExpect(status().isOk());
        getAs(staff, "/api/dashboard/monthly-purchases?months=3").andExpect(jsonPath(thisMonth).value(0));
    }

    private ResultActions createOrder() throws Exception {
        return postAs(staff, "/api/purchase-orders", order("""
                {"productId": %d, "quantity": 100, "unitPrice": 450.50},
                {"productId": %d, "quantity": 20, "unitPrice": 99.99}
                """.formatted(keyboard, mouse)));
    }

    private ResultActions placeOrder() throws Exception {
        return changeStatus(number(createOrder(), "$.id"), "PLACED").andExpect(status().isOk());
    }

    private ResultActions changeStatus(long id, String status) throws Exception {
        return patchAs(admin, "/api/purchase-orders/" + id + "/status", "{\"status\": \"" + status + "\"}");
    }

    private ResultActions receive(long id, long version, String lines) throws Exception {
        return postAs(staff, "/api/purchase-orders/" + id + "/receipts",
                "{\"version\": %d, \"items\": [%s]}".formatted(version, lines));
    }

    private String order(String lines) {
        return "{\"supplierId\": %d, \"items\": [%s]}".formatted(supplier, lines);
    }

    private String line(long itemId, int quantity) {
        return "{\"itemId\": %d, \"quantity\": %d}".formatted(itemId, quantity);
    }

    private void expectStock(long productId, int quantity) throws Exception {
        getAs(staff, "/api/products/" + productId).andExpect(jsonPath("$.quantityInStock").value(quantity));
    }
}
