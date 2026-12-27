# StockFlow

A retail inventory and purchase order system built with Spring Boot, MySQL and React.

When a shop tracks stock in a spreadsheet, the numbers drift away from the shelf and nobody can say why. StockFlow connects purchasing to stock: receiving an order updates the stock automatically, and **every stock change leaves a record** of what changed, who did it and why.

![StockFlow dashboard](docs/images/dashboard.png)

## What it does

| Role | Can do |
|---|---|
| Staff | View products, orders and reports, prepare draft orders, receive goods, adjust stock |
| Admin | Everything above, plus manage products, suppliers and users, and place or cancel orders |

## Architecture

```mermaid
flowchart LR
    R["React :5174"] -->|"JSON + JWT"| C["Controllers"]
    subgraph S["Spring Boot :8090"]
        C --> V["Services"] --> P["Repositories"]
    end
    P --> D[("MySQL")]
```

- **All-or-nothing receipts.** The order, the stock and the stock history change in one transaction. A test makes the history fail and proves that the stock change is undone.
- **No lost updates.** Optimistic locking rejects a change based on old data, including a receipt submitted twice.
- **Partial deliveries.** An order tracks what has arrived and never accepts more than was ordered.
- **Rules checked twice.** Java gives clear messages, and MySQL constraints protect the data underneath.
- **JWT security** with staff and admin roles. Passwords are stored as BCrypt hashes.

More detail: [architecture and design decisions](docs/01-architecture.md), [database and API](docs/02-database-and-api.md).

## Technology

Java 17, Spring Boot 4.2, Spring Security, Spring Data JPA, Hibernate, MySQL 8, React 19, Vite, Axios, JUnit 5, Mockito.

## Run it locally

You need Java 17, Maven, Node.js and MySQL 8. The scripts are written for macOS.

1. Create your settings file, then replace every `change-me` value in it:

   ```bash
   cp .env.example .env
   ```

2. Create the databases. Add `-p` if your MySQL root user has a password:

   ```bash
   ./database/setup.sh
   ```

3. Start the backend:

   ```bash
   ./run.sh
   ```

4. In a second terminal, add example data if you want it. This works only while there are no products or suppliers:

   ```bash
   ./database/load-sample-data.sh
   ```

5. Start the frontend:

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

6. Open http://localhost:5174 and log in with `ADMIN_EMAIL` and `ADMIN_PASSWORD` from `.env`. Create staff accounts on the Users page.

## Tests

```bash
cd backend
mvn test
```

The tests need MySQL. They use their own database, `stockflow_test`, so your data is not touched.

To try the API, import `postman/StockFlow.postman_collection.json` into Postman, set `adminPassword` in the collection variables, and run the folders in order.

## Known limits and next steps

- An order stays partly received if the supplier never sends the rest. A "close short" action would fix this.
- Inventory value uses the current purchase price, not the price paid for each batch.
- There is one stock location.
- Low stock is shown on a page. Scheduled email alerts are not included yet.
