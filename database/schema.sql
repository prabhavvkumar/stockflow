-- Creates the StockFlow tables. Safe to run again: it never drops anything.

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS products (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    sku               VARCHAR(50)    NOT NULL,
    name              VARCHAR(150)   NOT NULL,
    description       VARCHAR(1000)  NULL,
    category          VARCHAR(50)    NOT NULL,
    purchase_price    DECIMAL(12, 2) NOT NULL,
    selling_price     DECIMAL(12, 2) NOT NULL,
    quantity_in_stock INT            NOT NULL DEFAULT 0,
    reorder_level     INT            NOT NULL DEFAULT 0,
    active            BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at        DATETIME(6)    NOT NULL,
    updated_at        DATETIME(6)    NOT NULL,
    version           BIGINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT ck_products_prices CHECK (purchase_price >= 0 AND selling_price >= 0),
    CONSTRAINT ck_products_stock CHECK (quantity_in_stock >= 0),
    CONSTRAINT ck_products_reorder_level CHECK (reorder_level >= 0),
    INDEX idx_products_category (category)
);

CREATE TABLE IF NOT EXISTS suppliers (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(150) NOT NULL,
    email      VARCHAR(255) NULL,
    phone      VARCHAR(20)  NULL,
    address    VARCHAR(500) NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
);

-- MySQL creates an index for every foreign key by itself.
CREATE TABLE IF NOT EXISTS purchase_orders (
    id                     BIGINT         NOT NULL AUTO_INCREMENT,
    supplier_id            BIGINT         NOT NULL,
    created_by_id          BIGINT         NOT NULL,
    status                 VARCHAR(20)    NOT NULL,
    -- Empty until the order is placed.
    order_date             DATE           NULL,
    expected_delivery_date DATE           NULL,
    total_amount           DECIMAL(18, 2) NOT NULL,
    created_at             DATETIME(6)    NOT NULL,
    updated_at             DATETIME(6)    NOT NULL,
    version                BIGINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT fk_orders_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers (id),
    CONSTRAINT fk_orders_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT ck_orders_total CHECK (total_amount >= 0),
    INDEX idx_orders_status (status),
    INDEX idx_orders_order_date (order_date)
);

CREATE TABLE IF NOT EXISTS purchase_order_items (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    purchase_order_id BIGINT         NOT NULL,
    product_id        BIGINT         NOT NULL,
    quantity          INT            NOT NULL,
    received_quantity INT            NOT NULL DEFAULT 0,
    -- The price agreed for this order. Later price changes must not affect it.
    unit_price        DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_items_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders (id),
    CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    -- A product can appear only once in an order.
    CONSTRAINT uk_items_order_product UNIQUE (purchase_order_id, product_id),
    CONSTRAINT ck_items_quantity CHECK (quantity >= 1),
    CONSTRAINT ck_items_received CHECK (received_quantity BETWEEN 0 AND quantity),
    CONSTRAINT ck_items_unit_price CHECK (unit_price >= 0)
);

-- The history of every stock change. Rows are added, never changed.
CREATE TABLE IF NOT EXISTS stock_movements (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    product_id        BIGINT       NOT NULL,
    -- Filled only when the stock came from a purchase order.
    purchase_order_id BIGINT       NULL,
    created_by_id     BIGINT       NOT NULL,
    movement_type     VARCHAR(20)  NOT NULL,
    quantity          INT          NOT NULL,
    previous_quantity INT          NOT NULL,
    new_quantity      INT          NOT NULL,
    remarks           VARCHAR(300) NULL,
    created_at        DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_movements_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT fk_movements_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_orders (id),
    CONSTRAINT fk_movements_created_by FOREIGN KEY (created_by_id) REFERENCES users (id),
    CONSTRAINT ck_movements_quantity CHECK (quantity >= 1),
    CONSTRAINT ck_movements_stock CHECK (previous_quantity >= 0 AND new_quantity >= 0)
);
