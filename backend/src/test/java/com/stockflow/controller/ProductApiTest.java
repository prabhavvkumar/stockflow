package com.stockflow.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class ProductApiTest extends ApiTest {

    private static final String PRODUCT = """
            {"sku": "%s", "name": "%s", "category": "Test-A", "purchasePrice": 100, "sellingPrice": %s,
             "reorderLevel": 5}
            """;

    @Test
    void aNewProductHasNoStockAndACleanSku() throws Exception {
        postAs(admin, "/api/products", PRODUCT.formatted(" kb-01 ", "Keyboard", "150"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("KB-01"))
                .andExpect(jsonPath("$.quantityInStock").value(0))
                .andExpect(jsonPath("$.lowOnStock").value(true));
    }

    @Test
    void theSameSkuCannotBeUsedTwice() throws Exception {
        createProduct("KB-01");
        long other = createProduct("KB-02");

        postAs(admin, "/api/products", PRODUCT.formatted("kb-01", "Copy", "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("SKU_ALREADY_USED"));
        putAs(admin, "/api/products/" + other, PRODUCT.formatted("KB-01", "Copy", "1"))
                .andExpect(status().isConflict());
    }

    @Test
    void editingAProductDoesNotChangeItsStock() throws Exception {
        long id = createProduct("KB-01");
        postAs(staff, "/api/inventory/" + id + "/adjustments",
                "{\"type\": \"STOCK_IN\", \"quantity\": 8, \"remarks\": \"Opening stock\"}");

        putAs(admin, "/api/products/" + id, PRODUCT.formatted("KB-01", "New name", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New name"))
                .andExpect(jsonPath("$.quantityInStock").value(8));
    }

    @Test
    void searchFilterAndSortWorkTogether() throws Exception {
        postAs(admin, "/api/products", PRODUCT.formatted("ZZ-1", "Desk lamp large", "900"));
        postAs(admin, "/api/products", PRODUCT.formatted("ZZ-2", "Desk lamp small", "300"));
        postAs(admin, "/api/products", PRODUCT.formatted("ZZ-3", "Chair", "100"));

        getAs(staff, "/api/products?search=desk LAMP&category=Test-A&active=true&sort=PRICE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].sku").value(contains("ZZ-2", "ZZ-1")));
        getAs(staff, "/api/products/categories")
                .andExpect(jsonPath("$").value(hasItem("Test-A")));
        getAs(staff, "/api/products?sort=PASSWORD").andExpect(status().isBadRequest());
    }

    @Test
    void staffCanReadButNotChangeProductsAndSuppliers() throws Exception {
        long id = createProduct("KB-01");

        getAs(staff, "/api/products/" + id).andExpect(status().isOk());
        postAs(staff, "/api/products", PRODUCT.formatted("KB-09", "X", "1")).andExpect(status().isForbidden());
        patchAs(staff, "/api/products/" + id + "/active", "{\"active\": false}").andExpect(status().isForbidden());
        postAs(staff, "/api/suppliers", "{\"name\": \"X\"}").andExpect(status().isForbidden());
    }

    @Test
    void invalidPricesReturn400AndAnUnknownIdReturns404() throws Exception {
        postAs(admin, "/api/products", PRODUCT.formatted("KB-01", "Keyboard", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.sellingPrice").exists());
        getAs(staff, "/api/products/999999999").andExpect(status().isNotFound());
    }

    @Test
    void suppliersCanBeEditedSearchedAndDeactivated() throws Exception {
        long id = createSupplier();

        putAs(admin, "/api/suppliers/" + id, "{\"name\": \"Zenith Test Supply\", \"phone\": \"+91 98765\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+91 98765"));
        patchAs(admin, "/api/suppliers/" + id + "/active", "{\"active\": false}").andExpect(status().isOk());

        getAs(staff, "/api/suppliers?search=zenith test&active=false")
                .andExpect(jsonPath("$.totalItems").value(1));
        getAs(staff, "/api/suppliers?search=zenith test&active=true")
                .andExpect(jsonPath("$.totalItems").value(0));
    }
}
