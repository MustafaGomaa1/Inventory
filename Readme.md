# StockFlow

**Enterprise Inventory & Warehouse Management Platform**

A backend system that lets a company manage multiple warehouses, track every inventory movement, process purchase and sales orders, reserve stock safely under concurrency, and keep a full audit trail.

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-blue)
![Status](https://img.shields.io/badge/status-in%20development-yellow)

> **Status:** early development. The checklist in [Project Status](#project-status) shows what is implemented today. Sections marked *(planned)* describe the target design.

---

## Table of Contents

- [Business Problem](#business-problem)
- [Key Features](#key-features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [API Documentation](#api-documentation)
- [Testing](#testing)
- [Documentation](#documentation)
- [Project Status](#project-status)
- [Future Improvements](#future-improvements)
- [Author](#author)

---

## Business Problem

A trading company with several warehouses, hundreds of products, and multiple suppliers struggles with:

1. Not knowing the real stock level in each warehouse.
2. Selling products that are not actually available (overselling).
3. No accountability for who changed stock quantities.
4. Discrepancies between what a warehouse ships and what another receives.
5. Discovering low stock too late.
6. No clear view of an order's lifecycle from creation to delivery.

StockFlow solves these with one central system that enforces inventory rules and records every operation.

**Core business invariant:** stock can never become negative as a result of any sale, reservation, or transfer.

---

## Key Features

*(planned unless checked in [Project Status](#project-status))*

- **Identity & Access:** JWT authentication, refresh-token rotation, role-based permissions, and **warehouse-level authorization** (a user only sees their assigned warehouses).
- **Product Catalog:** products with unique SKUs, categories, units, minimum stock levels, and archiving (no hard delete of history).
- **Warehouse Management:** multiple warehouses, employee assignment, activation/deactivation.
- **Inventory Engine:** on-hand / reserved / available balances, an **append-only inventory ledger**, stock in/out, and approved adjustments.
- **Procurement:** suppliers, purchase orders with approval, **partial receiving**, and goods receipts.
- **Sales:** sales orders with stock **reservation**, confirmation, cancellation, and dispatch.
- **Stock Transfers:** dispatch and receive are separate steps with **in-transit tracking** and discrepancy recording.
- **Concurrency Safety:** no overselling under simultaneous requests (pessimistic locking with a deterministic lock order).
- **Idempotency:** safe retries for sensitive operations using an `Idempotency-Key` header.
- **Audit & Reporting:** audit log of sensitive actions; stock, movement, low-stock, purchase, and sales reports.
- **Notifications & Background Jobs:** low-stock alerts and automatic reservation expiry.

### Inventory model

```
Available = On-Hand - Reserved
```

| Event | On-Hand | Reserved | Available |
| --- | --- | --- | --- |
| Initial stock | 50 | 0 | 50 |
| Reserve 10 for an order | 50 | 10 | 40 |
| Cancel before dispatch | 50 | 0 | 50 |
| Dispatch the order | 40 | 0 | 40 |

---

## Tech Stack

| Area | Technology |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 3.x |
| Security | Spring Security, JWT |
| Persistence | Spring Data JPA, PostgreSQL |
| Migrations | Flyway |
| API Docs | springdoc-openapi (Swagger UI) |
| Testing | JUnit 5, Mockito, AssertJ, Testcontainers, ArchUnit |
| Build | Maven |
| Containers | Docker, Docker Compose |
| CI | GitHub Actions |

---

## Architecture

StockFlow is a **modular monolith**: one deployable application with strict module boundaries. This keeps multi-step business operations (for example, "reserve stock and update the order") inside a single database transaction.

```mermaid
flowchart LR
    Client[API Client] --> API[Spring Boot REST API]
    subgraph StockFlow
        Identity
        Catalog
        Warehouse
        Inventory
        Procurement
        Sales
        Transfer
        Audit
        Notification
        Reporting
    end
    API --> StockFlow
    StockFlow --> DB[(PostgreSQL)]
    Procurement --> Inventory
    Sales --> Inventory
    Transfer --> Inventory
```

**Module rules**

- Modules talk to each other only through their public `api` package.
- No module reads or writes another module's tables or repositories.
- `inventory` is the single source of truth for stock; it never depends on `sales`, `procurement`, or `transfer`.
- Boundaries are enforced by ArchUnit tests in CI.

**Key design decisions** (see `docs/decisions/`)

- Inventory balance is kept per `(warehouse, product)` in V1.
- Reserved quantity is a stored counter, protected by database `CHECK` constraints.
- The inventory ledger and audit log are append-only, enforced by database triggers.
- Locks are always taken in a fixed order to prevent deadlocks.

---

## Project Structure

```
stockflow/
├── docs/
│   ├── requirements/      # BRD, PRD
│   ├── architecture/      # architecture notes and diagrams
│   ├── database/          # ERD
│   ├── api/               # API guidelines
│   └── decisions/         # Architecture Decision Records (ADRs)
├── src/
│   ├── main/java/com/stockflow/
│   │   ├── shared/
│   │   ├── identity/
│   │   ├── catalog/
│   │   ├── warehouse/
│   │   ├── inventory/
│   │   ├── procurement/
│   │   ├── sales/
│   │   ├── transfer/
│   │   ├── audit/
│   │   ├── notification/
│   │   └── reporting/
│   └── test/
├── docker/
├── .github/workflows/ci.yml
├── compose.yaml
├── Dockerfile
├── pom.xml
├── .env.example
└── README.md
```

Each module follows the same layout: `api`, `application`, `domain`, `infrastructure`, `web`.

---

## Getting Started

### Prerequisites

- Java 21
- Maven 3.9+ (or the included wrapper)
- Docker and Docker Compose

### Run with Docker Compose *(planned)*

```bash
cp .env.example .env        # then set DB_PASSWORD and JWT_SECRET
docker compose up --build
```

The API will be available at `http://localhost:8080`.

### Run locally

```bash
docker compose up -d db     # start PostgreSQL only
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

### Configuration

All secrets come from environment variables. Never commit real credentials.

| Variable | Description |
| --- | --- |
| `DB_PASSWORD` | PostgreSQL password |
| `JWT_SECRET` | Secret used to sign access tokens |
| `SPRING_PROFILES_ACTIVE` | `local`, `test`, or `prod` |

---

## API Documentation

Swagger UI is available at `http://localhost:8080/swagger-ui.html` once the application is running *(planned)*.

Conventions:

- Base path: `/api/v1`
- Sensitive operations require an `Idempotency-Key` header.
- Lists are paginated: `?page=0&size=20&sort=createdAt,desc` (max size 100).
- Errors follow RFC 9457 Problem Details with a stable `code` field.

| Module | Example endpoints |
| --- | --- |
| Auth | `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh` |
| Products | `GET/POST /api/v1/products` |
| Warehouses | `GET/POST /api/v1/warehouses` |
| Inventory | `GET /api/v1/inventory`, `POST /api/v1/inventory/adjustments` |
| Purchasing | `POST /api/v1/purchase-orders/{id}/receipts` |
| Sales | `POST /api/v1/sales-orders/{id}/reserve` |
| Transfers | `POST /api/v1/transfers/{id}/dispatch` |

---

## Testing

```bash
./mvnw verify            # unit + integration tests (needs Docker for Testcontainers)
```

Test levels:

- **Unit:** domain rules and state machines (JUnit 5, Mockito, AssertJ).
- **Integration:** real PostgreSQL via Testcontainers (constraints, migrations, transactions, locking).
- **API / Security:** MockMvc (401, 403, validation, warehouse isolation).
- **Concurrency:** simultaneous reservations must never exceed available stock.
- **Architecture:** ArchUnit enforces module boundaries.

---

## Documentation

- [Business Requirements Document](docs/requirements/BRD.md)
- [Product Requirements Document](docs/requirements/PRD.md)
- [Technical Plan](docs/architecture/technical-plan.md)
- [Architecture Decision Records](docs/decisions/)

---

## Project Status

Update this list as work progresses.

- [ ] Step 0 — Repository & project setup
- [ ] Step 1 — Foundation (Docker, Flyway, error handling, test infrastructure)
- [ ] Step 2 — Identity & Security
- [ ] Step 3 — Product Catalog
- [ ] Step 4 — Warehouse Management
- [ ] Step 5 — Inventory Core (balances and ledger)
- [ ] Step 6 — Sales Orders, Reservation, Idempotency
- [ ] Step 7 — Concurrency Hardening
- [ ] Step 8 — Procurement
- [ ] Step 9 — Stock Transfers
- [ ] Step 10 — Audit & Reporting
- [ ] Step 11 — Background Jobs & Notifications
- [ ] Step 12 — CI/CD, documentation, demo

---

## Future Improvements

Out of scope for the first version:

- Backorders and returns workflow
- Multiple units of measure with conversion
- Storage-location-level balances
- Frontend client
- Barcode scanning
- Forecasting and BI analytics
- Multi-company (SaaS) support

---

## Author

**Mustafa Gomaa**
[GitHub](https://github.com/MustafaGomaa1) · [LinkedIn](https://www.linkedin.com/in/mustafa-gomaa-mahmoud)