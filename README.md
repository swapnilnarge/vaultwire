# VaultWire

**ACID-Compliant Double-Entry Financial Ledger & Wallet API**

![Java](https://img.shields.io/badge/Java-21%20LTS-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.x-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200?logo=flyway&logoColor=white)
![Testcontainers](https://img.shields.io/badge/Testcontainers-2.x-2496ED?logo=docker&logoColor=white)

> **Current Stage — Milestone 1 (Project Foundation & Account Management):**
> Maven build (`pom.xml`), PostgreSQL 17 `docker-compose.yml`, strict schema validation (`ddl-auto: validate`), and Flyway `V1__create_accounts.sql` are complete. Currently implementing the `account` domain layer (`Account`, `AccountRepository`, `AccountService`, `AccountController`) and `AccountControllerIT`.

---

## Why VaultWire?

Naive wallet implementations mutate balances in place (`balance = balance - 100`), destroying auditability and exposing funds to race conditions or duplicate-retry double-spending under concurrent load.

VaultWire enforces strict financial write integrity through five architectural guarantees:

1. **Immutable Double-Entry Ledger:** Every deposit and transfer writes paired append-only `DEBIT` and `CREDIT` entries inside a single `@Transactional` boundary (`SUM(debits) == SUM(credits)`). Balances are never overwritten blindly, and ledger rows are locked against modification by both Hibernate `@Immutable` and a PostgreSQL `BEFORE UPDATE OR DELETE` trigger.
2. **Deadlock-Free Pessimistic Concurrency:** All touched accounts (`sender`, `receiver`, and `SYSTEM_FEE_REVENUE` when `fee > 0`) are locked via single-row `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) in globally sorted ascending `id` order, eliminating circular deadlocks. A transaction-local `SET LOCAL lock_timeout = '3s'` prevents connection pool state leakage and fails fast under extreme contention.
3. **Atomic Idempotency:** Both transfers and deposits require a UUID `Idempotency-Key` header. Keys are claimed atomically via native PostgreSQL `INSERT ... ON CONFLICT DO NOTHING` inside the active transaction using a canonical SHA-256 fingerprint (`Method + Path + scale-4 normalized JSON body`). Completed `2xx` responses replay safely; payload mismatches fail with `422 Unprocessable Entity` (distinct RFC 7807 `ProblemDetail` `type` URI from `422 Insufficient Funds`).
4. **Strategy-Based Fee Engine:** Transfer fee tiers (`STANDARD` vs. `INSTANT`) are decoupled behind a `FeeStrategy` interface (`BigDecimal` at scale 4, `RoundingMode.HALF_UP`). The 3rd credit leg to `SYSTEM_FEE_REVENUE` is recorded conditionally only when `fee > 0`.
5. **Monotonic Keyset Audit Pagination:** Account ledger history is paginated using monotonically increasing entry IDs (`id < :cursor`) with date-range filtering—preventing heap exhaustion and avoiding timestamp ordering skew under concurrent row locks.

---

## Accounting Model & Domain Invariants

* **Currency & Precision:** Single-currency (**INR**) modeled with `NUMERIC(19, 4)` in PostgreSQL and `BigDecimal` (`RoundingMode.HALF_UP`) in Java. Inputs exceeding 4 decimal places are rejected with `400 Bad Request`.
* **Wallet Convention:** `DEBIT` decreases an account balance; `CREDIT` increases an account balance.
* **Zero-Sum Invariants:**
  * `SUM(debits) == SUM(credits)` holds on every committed transaction.
  * `SUM(all account balances) == 0.0000` holds across the entire database after every committed transaction.

| Account Type | Identifier (`code`) | Balance Constraint | Purpose |
| :--- | :--- | :--- | :--- |
| **`CUSTOMER`** | `NULL` | `balance >= 0.0000` | End-user wallets (`ACTIVE`, `FROZEN`, `CLOSED`) |
| **`SYSTEM`** | `SYSTEM_FUNDING` | Unbounded (can go negative) | Counterparty source for external customer deposits |
| **`SYSTEM`** | `SYSTEM_FEE_REVENUE` | `balance >= 0.0000` | Collects non-zero transfer fees (`fee > 0`) |

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language & Runtime** | Java 21 (LTS) |
| **Framework** | Spring Boot 4.1.x (`webmvc`, `data-jpa`, `validation`) |
| **Database & Migrations** | PostgreSQL 17, Flyway (`flyway-database-postgresql`), Hibernate (`ddl-auto: validate`) |
| **API Contracts & Errors** | Springdoc OpenAPI 3.x (Swagger UI), RFC 7807 `ProblemDetail` |
| **Testing & CI** | JUnit 5, Mockito (`@MockitoBean`), MockMvc, Testcontainers 2 (`postgresql`), Maven Failsafe (`*IT`), GitHub Actions |
| **Packaging** | Multi-stage Dockerfile, Docker Compose |

---

## Project Architecture & Layout

Detailed Mermaid ER/sequence diagrams and Architecture Decision Records live in [`docs/architecture.md`](docs/architecture.md) and [`docs/decisions.md`](docs/decisions.md).

```text
vaultwire/
├── .github/workflows/ci.yml            # GitHub Actions pipeline running `mvn verify`
├── Dockerfile                          # Multi-stage Java 21 container build
├── docker-compose.yml                  # PostgreSQL 17 + VaultWire API services
├── docs/
│   ├── architecture.md                 # Mermaid ER diagram & lock/transfer sequence diagram
│   └── decisions.md                    # ADRs (locking, system accounts, idempotency, keyset pagination)
├── pom.xml                             # Spring Boot 4.1.x, Flyway, Testcontainers 2, Failsafe
└── src/
    ├── main/
    │   ├── java/com/swapnil/ledger/
    │   │   ├── account/                # Account entity, pessimistic lock queries, CRUD endpoints
    │   │   ├── common/                 # RFC 7807 ProblemDetail handler & CursorPageResponse
    │   │   ├── config/                 # OpenAPI configuration
    │   │   ├── fee/                    # Strategy pattern (STANDARD / INSTANT) & factory
    │   │   ├── idempotency/            # Native ON CONFLICT DO NOTHING & canonical SHA-256 hashing
    │   │   ├── ledger/                 # @Immutable LedgerEntry, keyset repository & query API
    │   │   └── transfer/               # Transfer orchestration, global ID lock ordering, deposits
    │   └── resources/
    │       ├── application.yml         # ddl-auto: validate, Flyway enabled
    │       └── db/migration/
    │           ├── V1__create_accounts.sql
    │           ├── V2__create_transfers_and_ledger_entries.sql
    │           ├── V3__seed_system_accounts.sql
    │           ├── V4__enforce_ledger_immutability_trigger.sql
    │           └── V5__create_idempotency_records.sql
    └── test/
        └── java/com/swapnil/ledger/
            ├── AbstractPostgresIT.java # Shared PostgreSQL 17 Testcontainer + targeted TRUNCATE
            ├── account/                # AccountControllerIT
            ├── fee/                    # FeeStrategyTest
            ├── idempotency/            # IdempotencyIT (2xx replay, concurrent wait, 422 mismatch)
            ├── ledger/                 # LedgerPaginationIT & LedgerImmutabilityIT
            └── transfer/               # Unit/MockMvc + DoubleSpend, DeadlockPrevention, LockTimeout, Rollback ITs
```

---

## Build Roadmap

### Milestone 1 — Project Foundation & Account Management *(In Progress)*
- [x] Configure `pom.xml` (Spring Boot 4.1.x, Flyway, PostgreSQL, Testcontainers 2, Springdoc 3.x, Maven Failsafe `*IT`)
- [x] Configure `docker-compose.yml` (PostgreSQL 17) & `application.yml` (`ddl-auto: validate`)
- [x] Author `V1__create_accounts.sql` with `NUMERIC(19, 4)` balances and database `CHECK` constraints
- [ ] Implement `Account` entity (`@Version` safety net), `AccountRepository`, `AccountService`, and `AccountController` (`POST`/`GET /api/v1/accounts`)
- [ ] Add `AccountControllerIT` against PostgreSQL Testcontainers and initialize `.github/workflows/ci.yml`

### Milestone 2 — Double-Entry Core & System Accounts
- [ ] Author `V2__create_transfers_and_ledger_entries.sql` and `V3__seed_system_accounts.sql` (`SYSTEM_FUNDING`, `SYSTEM_FEE_REVENUE`)
- [ ] Implement `@Immutable` `LedgerEntry` (no setters), `Transfer` entity, and `TransferService` with global ascending ID row locking and `SET LOCAL lock_timeout = '3s'`
- [ ] Implement `GlobalExceptionHandler` with RFC 7807 `ProblemDetail` mappings (`400`, `404`, `409`, `422`, `503`)

### Milestone 3 — Immutability & Concurrency Proof Suite
- [ ] Author `V4__enforce_ledger_immutability_trigger.sql` (`BEFORE UPDATE OR DELETE` trigger)
- [ ] Build `AbstractPostgresIT` and unit/slice suites (`TransferServiceTest`, `TransferControllerTest`)
- [ ] Verify transactional safety with `TransactionRollbackIT`, `DoubleSpendConcurrencyIT` (20-thread race + zero-sum reconciliation), `DeadlockPreventionIT` (simultaneous `A→B` & `B→A`), `LockTimeoutIT`, and `LedgerImmutabilityIT`

### Milestone 4 — Atomic Idempotency & Strategy Pattern Fees
- [ ] Author `V5__create_idempotency_records.sql` and implement `IdempotencyService` (`INSERT ... ON CONFLICT DO NOTHING` + canonical SHA-256 fingerprint)
- [ ] Enforce UUID `Idempotency-Key` headers on `POST /api/v1/transfers` and `POST /api/v1/accounts/{id}/deposits` (`IdempotencyIT`)
- [ ] Implement `FeeStrategy` (`StandardFeeStrategy`, `InstantFeeStrategy`, `FeeStrategyFactory`) and `FeeStrategyTest`

### Milestone 5 — Pagination, Docker Packaging & Final Polish
- [ ] Implement keyset pagination (`GET /api/v1/accounts/{id}/ledger?cursor=...`) with date-range filters (`LedgerPaginationIT`)
- [ ] Finalize multi-stage `Dockerfile`, full-stack `docker-compose.yml`, and architectural documentation

---

## Local Setup & Verification

### Prerequisites
* Java 21 (JDK)
* Docker & Docker Compose

### 1. Clone and Start PostgreSQL 17
```bash
git clone [https://github.com/swapnilnarge/vaultwire.git](https://github.com/swapnilnarge/vaultwire.git)
cd vaultwire
docker compose up -d postgres
```

### 2. Run the Application
```bash
./mvnw spring-boot:run
```
Once running, interactive API documentation is available at `http://localhost:8080/swagger-ui.html`.

### 3. Run Unit & Integration Tests
```bash
# Fast unit and MockMvc slice tests (Maven Surefire)
./mvnw test

# Full build including PostgreSQL Testcontainers concurrency & immutability suites (Maven Failsafe)
./mvnw verify
```

---

## Known Trade-Offs & Scope Boundaries

* **Known Limitation — System Account Hot Rows:** Because every customer deposit locks `SYSTEM_FUNDING` and every fee-bearing transfer locks `SYSTEM_FEE_REVENUE`, high-throughput concurrent deposits or instant transfers serialize on those single rows. *Production mitigations:* shard system accounts across $N$ hash-partitioned buckets, or derive system balances asynchronously from immutable ledger entries without row-level locking.
* **Out of Scope:**
  * Authentication / RBAC (focused strictly on core ledger concurrency and accounting integrity)
  * Multi-currency FX conversion (single-currency **INR** ledger)
  * In-place transfer reversals (reversals in an immutable ledger are modeled as new compensating transfers)
