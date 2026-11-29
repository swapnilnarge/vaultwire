# VaultWire

**ACID-Compliant Double-Entry Financial Ledger & Wallet API**

![Java](https://img.shields.io/badge/Java-21%20LTS-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.x-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Testcontainers](https://img.shields.io/badge/Testcontainers-2.x-2496ED?logo=docker&logoColor=white)

> **Status — Milestone 1 (Foundation & Accounts):** Maven setup, PostgreSQL 17 `docker-compose.yml`, `ddl-auto: validate`, and Flyway `V1__create_accounts.sql` are complete. Currently building the `account` domain layer and integration tests.

---

## Engineering Highlights

Naive wallet apps overwrite balances in place (`balance -= 100`), sacrificing auditability and risking race conditions. VaultWire enforces financial write integrity across five layers:

* **Immutable Double-Entry Ledger:** Every deposit and transfer writes paired `DEBIT` and `CREDIT` rows inside a single `@Transactional` boundary (`SUM(debits) == SUM(credits)`). Entries are protected from mutation by Hibernate `@Immutable` and a PostgreSQL `BEFORE UPDATE OR DELETE` trigger.
* **Deadlock-Free Pessimistic Locking:** Touched accounts (`sender`, `receiver`, and `SYSTEM_FEE_REVENUE` when `fee > 0`) are locked via single-row `SELECT ... FOR UPDATE` in globally ascending `id` order, using transaction-local `SET LOCAL lock_timeout = '3s'` to fail fast without leaking pool state.
* **Atomic Idempotency:** Transfers and deposits require a UUID `Idempotency-Key` header, claimed via native `INSERT ... ON CONFLICT DO NOTHING` using a canonical SHA-256 fingerprint (`Method + Path + scale-4 JSON`). Completed `2xx` responses replay safely; payload mismatches return `422 Unprocessable Entity`.
* **Strategy-Pattern Fee Engine:** Transfer tiers (`STANDARD` vs. `INSTANT`) compute fees via `BigDecimal` (`HALF_UP`, scale 4), writing the 3rd credit leg to `SYSTEM_FEE_REVENUE` only when `fee > 0`.
* **Monotonic Keyset Pagination:** Ledger history paginates by strictly increasing entry ID (`id < :cursor`) with date-range filters, avoiding heap bloat and lock-induced timestamp skew.

---

## Accounting Model (INR)

All monetary amounts use `NUMERIC(19, 4)` (`BigDecimal` scale 4; inputs with `> 4` decimals return `400`). `DEBIT` decreases balance, `CREDIT` increases balance, and `SUM(all account balances) == 0.0000` holds after every committed transaction.

| Account Type | `code` | Balance Rule | Role |
| :--- | :--- | :--- | :--- |
| **`CUSTOMER`** | `NULL` | `>= 0.0000` | End-user wallets (`ACTIVE`, `FROZEN`, `CLOSED`) |
| **`SYSTEM`** | `SYSTEM_FUNDING` | Unbounded | Counterparty source for customer deposits |
| **`SYSTEM`** | `SYSTEM_FEE_REVENUE` | `>= 0.0000` | Collects non-zero transfer fees |

---

## Quick Start

```bash
git clone [https://github.com/swapnilnarge/vaultwire.git](https://github.com/swapnilnarge/vaultwire.git)
cd vaultwire

# 1. Start PostgreSQL 17
docker compose up -d postgres

# 2. Run the API (Swagger UI: http://localhost:8080/swagger-ui.html)
./mvnw spring-boot:run

# 3. Run unit tests (Surefire) + Testcontainers concurrency & immutability suites (Failsafe)
./mvnw verify
```

---

## Build Roadmap

* **Milestone 1 *(In Progress)*:** Project scaffold, PostgreSQL 17 + Flyway `V1`, `Account` CRUD & `AccountControllerIT`, CI pipeline.
* **Milestone 2:** `Transfer` & `@Immutable` `LedgerEntry` (`V2`–`V3`), system accounts, sorted pessimistic locking, RFC 7807 `ProblemDetail` errors.
* **Milestone 3:** DB immutability trigger (`V4`), rollback, 20-thread double-spend race, deadlock prevention, and lock-timeout integration tests.
* **Milestone 4:** Atomic `Idempotency-Key` engine (`V5`) and Strategy-pattern `STANDARD`/`INSTANT` fee calculation.
* **Milestone 5:** Keyset-paginated ledger API, multi-stage `Dockerfile`, and full-stack Docker Compose packaging.

---

## Architecture & Known Trade-Offs

* **Deep Dives:** See [`docs/architecture.md`](docs/architecture.md) for ER/sequence diagrams and [`docs/decisions.md`](docs/decisions.md) for ADRs on locking, system accounts, idempotency, and keyset pagination.
* **Known Limitation (System Hot Rows):** Concurrent deposits and fee-bearing transfers serialize on the single `SYSTEM_FUNDING` and `SYSTEM_FEE_REVENUE` rows. In production, this would be mitigated by sharding system accounts into $N$ hash-selected buckets or deriving system balances asynchronously from ledger entries.
* **Out of Scope:** Auth/RBAC, multi-currency FX, and in-place reversals (modeled instead as new compensating transfers).
