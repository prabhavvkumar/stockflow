# StockFlow architecture

This document explains the problem StockFlow solves, how it is structured, and why.

## 1. The problem and the solution

A shop that tracks stock in a spreadsheet runs into three problems. The number in the sheet stops matching the shelf, nobody can say why it changed, and products run out before anyone reorders.

StockFlow connects purchasing to stock. Staff prepare a purchase order, an admin places it with the supplier, and staff record the goods when they arrive. Receiving goods updates the stock automatically. **Every stock change leaves a record** of what changed, who did it and why.

| Role | Can do |
|---|---|
| Staff | View everything except users, prepare draft orders, receive goods, add or remove stock |
| Admin | Everything staff can do, plus manage products, suppliers and users, and place or cancel orders |

Staff prepare orders and an admin places them, so spending money always needs an admin.

## 2. Layered monolith

**Monolith:** the whole backend is one application, deployed as one unit, with one database.

**Layered:** inside it, code is split by job. Each layer calls the one below it.

```mermaid
flowchart TD
    R["React frontend :5174"] -->|"HTTP, JSON, JWT"| S["Security filter: checks the token"]
    S --> C["Controller: HTTP in, HTTP out"]
    C --> V["Service: business rules, transactions"]
    V --> P["Repository: database access"]
    P --> H["Hibernate / JPA: objects to SQL"]
    H --> D[("MySQL: stockflow_db")]
```

| Layer | Responsible for | Must not do |
|---|---|---|
| Controller | Read the request, check its format, call a service, return a response | Business rules |
| Service | Rules, calculations, transactions | Know about HTTP |
| Repository | Load and save data | Decide business rules |
| Entity | Represent a table row, protect its own data | Be sent to the browser |
| DTO | Define the shape of requests and responses | Contain business logic |

**Why separate them?** You can test a stock rule without HTTP or a database. You can change a table without changing the API. When something breaks, you know where to look.

### Why a monolith and not microservices?

Receiving goods changes the order, the stock and the stock history **together**. In one application with one database, a single transaction guarantees that. If orders and inventory were separate services, that guarantee would be lost, and we would need events and compensation steps to get close to it.

| | Monolith | Microservices |
|---|---|---|
| Transactions | One can cover everything | Limited to one service |
| Calls between modules | Method call | Network call that can fail |
| Deployment | All together | Each service separately |
| Scaling | Copy the whole application | Copy only the busy part |
| A crash | Can stop everything | Other services can continue |
| Running and debugging | Simple | More processes and logs |

**The cost we accept:** we deploy everything together, and one serious fault can stop the whole application.

## 3. How Spring connects the layers

When the application starts, Spring creates one object of each class marked `@RestController`, `@Service` and so on. These objects are called **beans**. If a class needs another bean, it asks for it in its constructor:

```java
public PurchaseOrderService(PurchaseOrderRepository orderRepository) {
    this.orderRepository = orderRepository;
}
```

We never write `new PurchaseOrderService(...)` in the main code. Spring controlling object creation is **Inversion of Control**. Passing the objects in is **dependency injection**. In a test, we can pass in a mock instead.

## 4. Request lifecycle: creating a purchase order

```mermaid
sequenceDiagram
    participant R as React
    participant F as Security filter
    participant C as Controller
    participant S as Service
    participant P as Repository / Hibernate
    participant D as MySQL
    R->>F: POST /api/purchase-orders + JWT
    F->>C: token is valid
    C->>C: check DTO format
    C->>S: create(request, user)
    S->>P: find supplier and products
    P->>D: SELECT
    S->>S: check rules, calculate total
    S->>P: save(order)
    P->>D: INSERT order, INSERT items
    D-->>P: commit
    S-->>C: response DTO
    C-->>R: 201 Created
```

1. The user picks a supplier, products and quantities. React sends them as JSON with the login token.
2. The security filter checks the token. No valid token means `401`.
3. Spring turns the JSON into a DTO. `@Valid` checks its **format**: is the quantity at least 1? If not, `400`.
4. The service checks **business rules**: does the supplier exist, is it active, is a product listed twice?
5. The service calculates the total itself. It never trusts a total sent by the browser.
6. Hibernate turns `save(order)` into SQL `INSERT` statements for the order and its items.
7. MySQL commits, and the user gets `201 Created`. The order is a `DRAFT`, and **stock has not changed**.

## 5. Purchase order lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT: staff or admin creates
    DRAFT --> PLACED: admin places
    DRAFT --> CANCELLED: admin cancels
    PLACED --> PARTIALLY_RECEIVED: some goods arrive
    PLACED --> RECEIVED: all goods arrive
    PLACED --> CANCELLED: admin cancels
    PARTIALLY_RECEIVED --> PARTIALLY_RECEIVED: more goods arrive
    PARTIALLY_RECEIVED --> RECEIVED: the rest arrives
```

- Only a `DRAFT` can be edited. After placing, the supplier has the order, so it must not change silently.
- An order cannot be cancelled once goods have arrived, because stock has already changed.
- Any other change is rejected with `409 Conflict`.

## 6. Receiving goods: the most important operation

Example: we ordered 100 keyboards and 60 arrive.

1. Load the order. It must be `PLACED` or `PARTIALLY_RECEIVED`.
2. For each line, calculate `outstanding = ordered - already received`. Receiving more than that is rejected.
3. Add 60 to the line's received quantity.
4. Increase the product's stock, for example from 5 to 65.
5. Save a stock movement: `PURCHASE_RECEIPT, quantity 60, previous 5, new 65`.
6. Set the order to `PARTIALLY_RECEIVED`, or `RECEIVED` if nothing is outstanding.
7. Commit everything together.

### Why this needs a transaction

A **transaction** groups database changes so that they all happen or none do. Suppose step 4 succeeds and step 5 fails. Without a transaction, stock says 65 but no record explains it. With `@Transactional`, the database **rolls back**: stock returns to 5, as if nothing happened.

**ACID:**

| Letter | Meaning | Here |
|---|---|---|
| Atomicity | All or nothing | Order, stock and history change together |
| Consistency | Database rules still hold afterwards | Stock can never be below zero |
| Isolation | Unfinished work of one transaction does not disturb another | Nobody sees half a receipt |
| Durability | Committed data survives a crash | A confirmed receipt is not lost |

By default, Spring rolls back on **unchecked** exceptions (`RuntimeException`) and errors, not on checked ones. Our own exceptions are unchecked for this reason.

### Two people at the same moment

Two staff members both read stock as 5. One adds 10 and saves 15. The other adds 20 and saves 25. The first 10 has disappeared. This is a **lost update**, and a transaction alone does not prevent it here.

We use **optimistic locking**. Each product and order has a `version` number. Hibernate updates a row only if its version has not changed since it was read. The second person gets `409` and tries again with fresh data.

**The double-click problem:** if "Receive 40" is sent twice, one after the other, both could be valid partial deliveries. So the browser also sends the order version it was looking at. The first request increases the version, and the second is rejected as out of date.

A detail: a second partial delivery changes the order's *items* but not its status, so the *order* row could stay the same, and Hibernate would not increase its version. Every change therefore also sets `updated_at` on the order, which makes Hibernate update the row and its version.

## 7. Security in short

- **Authentication** (who are you?): login compares the password with its BCrypt hash and returns a signed JWT valid for 30 minutes. Failure is `401`.
- **Authorization** (are you allowed?): the role in the token decides. Failure is `403`.
- There is **no public registration**. This is an internal tool, so an admin creates accounts. The first admin is created at startup from environment variables.
- Passwords and secrets live in `.env`, which is never committed.

## 8. Technology

| Technology | Why we need it |
|---|---|
| Java 17 | Long-term support version, records and switch expressions |
| Spring Boot 4.2.1 | Starts the application, configures Spring, manages dependency versions |
| Spring Web MVC | REST controllers and JSON |
| Spring Data JPA + Hibernate | Maps classes to tables and generates common SQL |
| Bean Validation | Checks such as `@NotBlank` and `@Positive` |
| Spring Security | Login, JWT checks, roles |
| MySQL 8 | Relationships and transactions, which this domain depends on |
| React 19, React Router, Axios, Vite | Screens, page navigation, API calls, development server |
| JUnit 5, Mockito, Spring Boot Test | Fast rule tests, plus integration tests on a real MySQL test database |

**ORM** (object-relational mapping) means mapping Java objects to table rows. **JPA** is the Java standard for it. **Hibernate** is the library that does the work.

## 9. Design decisions

| Decision | Why | Alternative | Cost of our choice |
|---|---|---|---|
| Layered monolith | One transaction covers order, stock and history | Microservices | Deployed and scaled as one unit |
| Stock number **and** movement history | Fast to read, and every change is explained | Calculate stock from history each time | Both must change together, so all changes go through one service |
| Optimistic locking | Conflicts are rare, and nobody waits | Lock the row (`SELECT ... FOR UPDATE`) | The user must sometimes retry |
| Deactivate, never delete | Old orders still refer to the product or supplier | Delete the row | Lists must filter inactive rows |
| SQL scripts create tables, Hibernate only validates | We control the exact tables and constraints | Let Hibernate create them | Schema changes are written by hand |
| DTOs as Java records, no Lombok | Records already remove most repeated code | Lombok | A few getters written by hand in entities |
| Mapping in a `from(...)` method on each DTO | Few fields, easy to follow | Separate mapper classes | Would need moving if mapping became complex |
| Plain CSS | No extra build tool | Tailwind CSS | We write our own styles |

## 10. Known limits

- If a supplier never delivers the remaining goods, the order stays `PARTIALLY_RECEIVED`. A "close short" action would fix this.
- Inventory value uses the current purchase price, not the price paid for each batch (FIFO costing).
- There is one stock location. Several warehouses would need a stock row per product and warehouse.
- Low stock is shown on a page. Scheduled email alerts are a possible next step.
- A token cannot be cancelled before it expires.
