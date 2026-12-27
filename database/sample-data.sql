-- Example suppliers, products, orders and stock history.
-- Run it with ./database/load-sample-data.sh, which checks that the database is empty first.
START TRANSACTION;

SET @admin = (SELECT id FROM users WHERE role = 'ADMIN' ORDER BY id LIMIT 1);
SET @now = UTC_TIMESTAMP(6);

INSERT INTO suppliers (name, email, phone, address, created_at) VALUES
    ('Metro Traders', 'sales@metrotraders.example', '+91 98000 00001', '12 Market Road, Pune', @now),
    ('Bright Office Supply', 'orders@brightoffice.example', '+91 98000 00002', '4 Station Street, Mumbai', @now),
    ('Northline Electronics', 'hello@northline.example', '+91 98000 00003', '88 Ring Road, Delhi', @now);

INSERT INTO products (sku, name, description, category, purchase_price, selling_price, reorder_level,
                      created_at, updated_at) VALUES
    ('KB-01', 'Wireless keyboard', 'Full size, USB receiver', 'Electronics', 850.00, 1299.00, 15, @now, @now),
    ('MS-01', 'Wireless mouse', NULL, 'Electronics', 420.00, 699.00, 20, @now, @now),
    ('HD-01', 'USB headset', 'With microphone', 'Electronics', 1100.00, 1799.00, 10, @now, @now),
    ('NB-01', 'Ruled notebook', '200 pages', 'Stationery', 45.00, 80.00, 50, @now, @now),
    ('PN-01', 'Blue pen, pack of 10', NULL, 'Stationery', 60.00, 110.00, 40, @now, @now),
    ('DL-01', 'Desk lamp', 'LED, adjustable arm', 'Furniture', 780.00, 1250.00, 8, @now, @now);

SET @metro = (SELECT id FROM suppliers WHERE name = 'Metro Traders');
SET @bright = (SELECT id FROM suppliers WHERE name = 'Bright Office Supply');
SET @north = (SELECT id FROM suppliers WHERE name = 'Northline Electronics');
SET @kb = (SELECT id FROM products WHERE sku = 'KB-01');
SET @ms = (SELECT id FROM products WHERE sku = 'MS-01');
SET @hd = (SELECT id FROM products WHERE sku = 'HD-01');
SET @nb = (SELECT id FROM products WHERE sku = 'NB-01');
SET @pn = (SELECT id FROM products WHERE sku = 'PN-01');
SET @dl = (SELECT id FROM products WHERE sku = 'DL-01');

-- Order 1: fully received two months ago.
INSERT INTO purchase_orders (supplier_id, created_by_id, status, order_date, expected_delivery_date,
                             total_amount, created_at, updated_at)
VALUES (@north, @admin, 'RECEIVED', CURDATE() - INTERVAL 2 MONTH, CURDATE() - INTERVAL 7 WEEK,
        55000.00, @now - INTERVAL 2 MONTH, @now - INTERVAL 7 WEEK);
SET @order1 = LAST_INSERT_ID();
INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity, received_quantity, unit_price) VALUES
    (@order1, @kb, 40, 40, 850.00),
    (@order1, @ms, 50, 50, 420.00);

-- Order 2: partly received last month.
INSERT INTO purchase_orders (supplier_id, created_by_id, status, order_date, expected_delivery_date,
                             total_amount, created_at, updated_at)
VALUES (@bright, @admin, 'PARTIALLY_RECEIVED', CURDATE() - INTERVAL 1 MONTH, CURDATE() + INTERVAL 5 DAY,
        15000.00, @now - INTERVAL 1 MONTH, @now - INTERVAL 2 WEEK);
SET @order2 = LAST_INSERT_ID();
INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity, received_quantity, unit_price) VALUES
    (@order2, @nb, 200, 120, 45.00),
    (@order2, @pn, 100, 0, 60.00);

-- Order 3: placed today. Order 4: still a draft.
INSERT INTO purchase_orders (supplier_id, created_by_id, status, order_date, expected_delivery_date,
                             total_amount, created_at, updated_at)
VALUES (@north, @admin, 'PLACED', CURDATE(), CURDATE() + INTERVAL 10 DAY, 22000.00, @now, @now);
INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity, unit_price)
VALUES (LAST_INSERT_ID(), @hd, 20, 1100.00);

INSERT INTO purchase_orders (supplier_id, created_by_id, status, total_amount, created_at, updated_at)
VALUES (@metro, @admin, 'DRAFT', 7800.00, @now, @now);
INSERT INTO purchase_order_items (purchase_order_id, product_id, quantity, unit_price)
VALUES (LAST_INSERT_ID(), @dl, 10, 780.00);

INSERT INTO stock_movements (product_id, purchase_order_id, created_by_id, movement_type, quantity,
                             previous_quantity, new_quantity, remarks, created_at) VALUES
    (@hd, NULL, @admin, 'STOCK_IN', 12, 0, 12, 'Opening stock', @now - INTERVAL 9 WEEK),
    (@pn, NULL, @admin, 'STOCK_IN', 25, 0, 25, 'Opening stock', @now - INTERVAL 9 WEEK),
    (@dl, NULL, @admin, 'STOCK_IN', 14, 0, 14, 'Opening stock', @now - INTERVAL 9 WEEK),
    (@kb, @order1, @admin, 'PURCHASE_RECEIPT', 40, 0, 40, NULL, @now - INTERVAL 7 WEEK),
    (@ms, @order1, @admin, 'PURCHASE_RECEIPT', 50, 0, 50, NULL, @now - INTERVAL 7 WEEK),
    (@nb, @order2, @admin, 'PURCHASE_RECEIPT', 120, 0, 120, NULL, @now - INTERVAL 2 WEEK),
    (@ms, NULL, @admin, 'STOCK_OUT', 32, 50, 18, 'Sold in store', @now - INTERVAL 1 WEEK),
    (@hd, NULL, @admin, 'STOCK_OUT', 9, 12, 3, 'Sold in store', @now - INTERVAL 3 DAY),
    (@kb, NULL, @admin, 'STOCK_OUT', 2, 40, 38, 'Damaged in storage', @now - INTERVAL 1 DAY);

-- Stock always equals the last movement, exactly as in the application.
UPDATE products p
SET p.quantity_in_stock = (SELECT m.new_quantity FROM stock_movements m
                           WHERE m.product_id = p.id ORDER BY m.id DESC LIMIT 1);

COMMIT;
