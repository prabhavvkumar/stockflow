# StockFlow database and API design

## 1. ER diagram

```mermaid
erDiagram
    users ||--o{ purchase_orders : creates
    users ||--o{ stock_movements : records
    suppliers ||--o{ purchase_orders : receives
    purchase_orders ||--|{ purchase_order_items : contains
    products ||--o{ purchase_order_items : "is ordered in"
    products ||--o{ stock_movements : has
    purchase_orders |o--o{ stock_movements : causes
    users {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR role
        BOOLEAN active
        DATETIME created_at
    }
    products {
        BIGINT id PK
        VARCHAR sku UK
        VARCHAR name
        VARCHAR description
        VARCHAR category
        DECIMAL purchase_price
        DECIMAL selling_price
        INT quantity_in_stock
        INT reorder_level
        BOOLEAN active
        DATETIME created_at
        DATETIME updated_at
        BIGINT version
    }
    suppliers {
        BIGINT id PK
        VARCHAR name
        VARCHAR email
        VARCHAR phone
        VARCHAR address
        BOOLEAN active
        DATETIME created_at
    }
    purchase_orders {
        BIGINT id PK
        BIGINT supplier_id FK
        BIGINT created_by_id FK
        VARCHAR status
        DATE order_date
        DATE expected_delivery_date
        DECIMAL total_amount
        DATETIME created_at
        DATETIME updated_at
        BIGINT version
    }
    purchase_order_items {
        BIGINT id PK
        BIGINT purchase_order_id FK
        BIGINT product_id FK
        INT quantity
        INT received_quantity
        DECIMAL unit_price
    }
    stock_movements {
        BIGINT id PK
        BIGINT product_id FK
        BIGINT purchase_order_id FK
        BIGINT created_by_id FK
        VARCHAR movement_type
        INT quantity
        INT previous_quantity
        INT new_quantity
        VARCHAR remarks
        DATETIME created_at
    }
```

## 2. Keys, constraints and types

- **Primary key (PK):** identifies one row. We use `BIGINT AUTO_INCREMENT`, so MySQL gives the next number.
- **Foreign key (FK):** must match a row in another table. MySQL refuses an order for a supplier that does not exist.
- **Unique (UK):** no two rows may share the value.
- **Check:** a rule on the value, such as `quantity_in_stock >= 0`.
- **Index:** like the index of a book, it finds rows without reading the whole table. It makes writes slightly slower, so we add one only where we search.

| Type | Used for | Why |
|---|---|---|
| `DECIMAL` / `BigDecimal` | Money | `double` cannot store 0.1 exactly, so totals drift |
| `INT` | Quantities | We count whole units |
| `VARCHAR` | Text, status, role | Status is saved as its name, so rows are readable and reordering the Java enum cannot break data |
| `DATE` | Order and delivery dates | The time of day does not matter |
| `DATETIME(6)` | When something happened | Stored in UTC |

## 3. The tables

### users

| Column | Meaning and rules |
|---|---|
| `full_name` | Required |
| `email` | Login name. Unique, stored in lower case |
| `password_hash` | BCrypt hash. The password itself is never stored |
| `role` | `ADMIN` or `STAFF` |
| `active` | A disabled user cannot log in |

### products

| Column | Meaning and rules |
|---|---|
| `sku` | Stock Keeping Unit: the shop's own code for a product. Unique |
| `name`, `description` | Name is required, description is optional |
| `category` | Text such as `Electronics`. Indexed, because we filter by it. A separate table becomes useful if categories get their own data |
| `purchase_price`, `selling_price` | Zero or more |
| `quantity_in_stock` | Starts at 0. `CHECK (quantity_in_stock >= 0)` is the last line of defence |
| `reorder_level` | Low stock means `quantity_in_stock <= reorder_level` |
| `active` | Inactive products cannot be ordered |
| `version` | Optimistic locking |

### suppliers

`name` is required. `email`, `phone` and `address` are contact details. `active` works as for products.

### purchase_orders

| Column | Meaning and rules |
|---|---|
| `supplier_id` | FK to `suppliers` |
| `created_by_id` | FK to `users`: who prepared it |
| `status` | `DRAFT`, `PLACED`, `PARTIALLY_RECEIVED`, `RECEIVED` or `CANCELLED`. Indexed |
| `order_date` | Set when the order is placed, so empty for a draft. Indexed for monthly reports |
| `expected_delivery_date` | Optional |
| `total_amount` | Calculated by the server and stored, so lists and reports need not add up items |
| `updated_at` | Set by every change, including changes to items, so the version always increases |
| `version` | Optimistic locking |

The **order number** shown to users, such as `PO-000012`, is made from the id. Storing it as well would be the same fact twice.

### purchase_order_items

| Column | Meaning and rules |
|---|---|
| `purchase_order_id`, `product_id` | FKs. Unique **together**, so a product appears once per order |
| `quantity` | At least 1 |
| `received_quantity` | Starts at 0. `CHECK (received_quantity BETWEEN 0 AND quantity)` |
| `unit_price` | The price agreed for **this order**. If the product's price changes later, old orders stay correct |

The **subtotal** is `quantity × unit_price`. We calculate it when needed, and the API returns it.

### stock_movements

| Column | Meaning and rules |
|---|---|
| `product_id` | FK to `products` |
| `purchase_order_id` | FK, filled only for goods received. Empty for manual changes |
| `created_by_id` | FK to `users`: who did it |
| `movement_type` | `PURCHASE_RECEIPT`, `STOCK_IN` or `STOCK_OUT` |
| `quantity` | Always positive. The type gives the direction |
| `previous_quantity`, `new_quantity` | Stock before and after |
| `remarks` | Required for manual changes: "2 damaged in storage" |

Rows are only added, never edited or deleted. A mistake is corrected with a new movement.

### What changed from the first idea

| Change | Why |
|---|---|
| Added `received_quantity` | Without it, partial deliveries cannot be tracked |
| Added `active` | We deactivate instead of deleting |
| Added `version` | Prevents lost updates |
| Added `created_by_id` | Shows who did what |
| `reference_id` became `purchase_order_id` | A real foreign key, which MySQL can check |
| `order_number` and `subtotal` are calculated | Avoids storing the same fact twice |

No extra tables are needed.

## 4. Relationships

**One-to-many:** one supplier has many purchase orders. **Many-to-one** is the same link seen from the other side: many orders belong to one supplier. The foreign key is always on the "many" side.

```java
@ManyToOne(fetch = FetchType.LAZY)       // many orders, one supplier
@JoinColumn(name = "supplier_id")        // the foreign key column
private Supplier supplier;
```

`LAZY` means the supplier is loaded only when we use it.

**Why two tables for an order?** An order has one supplier and date but many products. In one table, we would repeat the supplier and date for every product, or need columns such as `product1`, `product2`. Items also link orders and products, which is a many-to-many relationship with its own data (quantity and price).

**Why keep stock movements?** `quantity_in_stock = 65` tells you what, but not why. Movements answer "who changed this, when, and because of which order?"

## 5. REST basics

| Method | Meaning | Used for | Idempotent? |
|---|---|---|---|
| GET | Read | Lists, details, reports | Yes |
| POST | Create something or start an action | New product, receive goods | No |
| PUT | Replace all editable fields | Edit a product | Yes |
| PATCH | Change one part | Status, active | Not guaranteed |
| DELETE | Remove | **Not used**: we deactivate with PATCH | Yes |

**Idempotent** means that sending the request twice has the same effect as sending it once.

## 6. Endpoints

Every endpoint except login needs `Authorization: Bearer <token>` and can return `401`. Admin endpoints can return `403`. Endpoints with a body can return `400`. URLs with an id can return `404`.

Lists marked "page" accept `page` and `size` (at most 50). `GET /api/status` is public and shows that the application is running.

### Auth and users

| Method and URL | Who | Body | Success | Other errors |
|---|---|---|---|---|
| POST `/api/auth/login` | Public | `email, password` | 200 `token, expiresIn, user` | 401 wrong login |
| GET `/api/auth/me` | Any | none | 200 user | |
| GET `/api/users` | Admin | none | 200 list | |
| POST `/api/users` | Admin | `fullName, email, password, role` | 201 user | 409 email used |
| PATCH `/api/users/{id}/role` | Admin | `role` | 200 user | 409 own account |
| PATCH `/api/users/{id}/active` | Admin | `active` | 200 user | 409 own account |

### Products

| Method and URL | Who | Body | Success | Other errors |
|---|---|---|---|---|
| GET `/api/products?search=&category=&active=&sort=&page=&size=` | Any | none | 200 page | 400 unknown sort |
| GET `/api/products/categories` | Any | none | 200 list | |
| GET `/api/products/{id}` | Any | none | 200 product | |
| POST `/api/products` | Admin | `sku, name, description, category, purchasePrice, sellingPrice, reorderLevel` | 201 product | 409 SKU used |
| PUT `/api/products/{id}` | Admin | same as POST | 200 product | 409 SKU used |
| PATCH `/api/products/{id}/active` | Admin | `active` | 200 product | |

`sort` is `NAME`, `PRICE`, `STOCK` or `NEWEST`.

Stock is **not** an editable product field. It changes only through inventory or goods receipt, so there is always a movement. Opening stock is added with `STOCK_IN`.

### Suppliers

| Method and URL | Who | Body | Success |
|---|---|---|---|
| GET `/api/suppliers?search=&active=&page=&size=` | Any | none | 200 page |
| GET `/api/suppliers/{id}` | Any | none | 200 supplier |
| POST `/api/suppliers` | Admin | `name, email, phone, address` | 201 supplier |
| PUT `/api/suppliers/{id}` | Admin | same as POST | 200 supplier |
| PATCH `/api/suppliers/{id}/active` | Admin | `active` | 200 supplier |

A supplier's purchase history is `GET /api/purchase-orders?supplierId=3`.

### Purchase orders

| Method and URL | Who | Body | Success | Other errors |
|---|---|---|---|---|
| GET `/api/purchase-orders?status=&supplierId=&page=&size=` | Any | none | 200 page | |
| GET `/api/purchase-orders/{id}` | Any | none | 200 order + items | |
| POST `/api/purchase-orders` | Any | `supplierId, expectedDeliveryDate, items` | 201 order | 400 unknown or inactive supplier or product, or product listed twice |
| PUT `/api/purchase-orders/{id}` | Any | same as POST | 200 order | 400 as above, 409 not a draft |
| PATCH `/api/purchase-orders/{id}/status` | Admin | `status`: `PLACED` or `CANCELLED` | 200 order | 409 change not allowed |
| POST `/api/purchase-orders/{id}/receipts` | Any | `version, items` | 200 order | 409 wrong status, too many, or out-of-date version |

`PARTIALLY_RECEIVED` and `RECEIVED` cannot be set by hand. Only receiving goods leads there.

### Inventory and stock movements

| Method and URL | Who | Body | Success | Other errors |
|---|---|---|---|---|
| GET `/api/inventory?page=&size=` | Any | none | 200 page of active products | |
| GET `/api/inventory/low-stock` | Any | none | 200 list | |
| POST `/api/inventory/{productId}/adjustments` | Any | `type, quantity, remarks` | 201 movement | 409 not enough stock |
| GET `/api/stock-movements?productId=&type=&page=&size=` | Any | none | 200 page | |

### Dashboard

| Method and URL | Who | Success |
|---|---|---|
| GET `/api/dashboard/summary` | Any | 200 counts, pending orders, inventory value, low-stock count, recent movements |
| GET `/api/dashboard/monthly-purchases?months=6` | Any | 200 order count and amount per month |

- **Pending** orders are `PLACED` or `PARTIALLY_RECEIVED`.
- **Monthly purchases** count placed orders by `order_date` and leave out cancelled ones.

MySQL does the calculation, so we do not load every row into Java:

```sql
SELECT SUM(quantity_in_stock * purchase_price) FROM products;

SELECT YEAR(order_date), MONTH(order_date), COUNT(*), SUM(total_amount)
FROM purchase_orders
WHERE order_date IS NOT NULL AND status <> 'CANCELLED'
GROUP BY YEAR(order_date), MONTH(order_date);
```

`SUM` and `COUNT` are **aggregate functions**: many rows in, one value out. `GROUP BY` gives one result per month.

## 7. Examples

**Create an order:** `POST /api/purchase-orders`

```json
{
  "supplierId": 3,
  "expectedDeliveryDate": "2027-01-10",
  "items": [
    { "productId": 7, "quantity": 100, "unitPrice": 450.00 },
    { "productId": 9, "quantity": 20, "unitPrice": 1200.00 }
  ]
}
```

Response `201 Created`:

```json
{
  "id": 12,
  "orderNumber": "PO-000012",
  "supplier": { "id": 3, "name": "Metro Traders" },
  "status": "DRAFT",
  "orderDate": null,
  "expectedDeliveryDate": "2027-01-10",
  "totalAmount": 69000.00,
  "createdByName": "Asha Rao",
  "version": 0,
  "items": [
    { "id": 31, "productId": 7, "productName": "Keyboard", "quantity": 100,
      "receivedQuantity": 0, "unitPrice": 450.00, "subtotal": 45000.00 },
    { "id": 32, "productId": 9, "productName": "Monitor stand", "quantity": 20,
      "receivedQuantity": 0, "unitPrice": 1200.00, "subtotal": 24000.00 }
  ]
}
```

**Receive 60 keyboards** after the order is placed: `POST /api/purchase-orders/12/receipts`

```json
{
  "version": 1,
  "items": [ { "itemId": 31, "quantity": 60 } ]
}
```

The response is the updated order, now `PARTIALLY_RECEIVED`.

**Errors** always have the same shape:

```json
{
  "status": 409,
  "error": "RECEIPT_EXCEEDS_ORDER",
  "message": "Only 40 units of Keyboard are still outstanding",
  "path": "/api/purchase-orders/12/receipts",
  "fieldErrors": {}
}
```

| Code | Meaning |
|---|---|
| 200 / 201 | OK / created |
| 400 | The request is invalid |
| 401 | Not logged in, or the token expired |
| 403 | Logged in but not allowed |
| 404 | Does not exist |
| 409 | Conflicts with the current state |
| 500 | A bug on our side |
