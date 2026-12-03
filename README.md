# VaultWire: ACID-Compliant Double-Entry Ledger & Wallet API
 
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.x-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-336791)
![Status](https://img.shields.io/badge/status-in%20development-yellow)
 
A backend project that moves money correctly under concurrency: no lost updates, no double-spends, no duplicate charges on retries, and an audit trail that cannot be edited.
 
> **Status: in development (Milestone 1, foundation).** The project skeleton, database container and first migration exist. The REST endpoints are **not built yet**. This README describes the design and clearly separates what is done from what is planned.
 
## Why this project
 
Many demo apps update a balance in place (`balance = balance - 100`). That loses history, and two simultaneous requests can both succeed against the same funds. Financial systems cannot work that way: money must never be created, lost, or spent twice.
 
VaultWire is built around that rule. Balances change only through **double-entry transfers** written as immutable ledger rows, inside a single database transaction, with explicit locking.
 
## Project status
 
| Milestone | Scope | Status |
|---|---|---|
| 1. Foundation & accounts | Project setup, PostgreSQL via Docker Compose, `V1` accounts migration, Account API, CI | 🚧 In progress |
| 2. Double-entry core | Transfers and deposits, immutable ledger entries, system accounts | ⬜ Planned |
| 3. Concurrency proof suite | Race, deadlock, lock-timeout and immutability tests | ⬜ Planned |
| 4. Idempotency & fees | `Idempotency-Key` handling, strategy-pattern fee engine | ⬜ Planned |
| 5. Pagination & packaging | Keyset pagination, Dockerfile, CI polish, final docs | ⬜ Planned |
 
**Done so far (Milestone 1)**
 
- [x] `pom.xml` configured (Spring Boot 4.1.x, JPA, validation, Flyway, Testcontainers, Springdoc, Failsafe)
- [x] `docker-compose.yml` (PostgreSQL 17) and `application.yml` (`ddl-auto: validate`)
- [x] `V1__create_accounts.sql` (`NUMERIC(19,4)` balance, unique `code`, `CHECK` constraints on type, status and balance)
 
**Next up**
 
- [ ] `Account` entity, repository, service and controller
- [ ] `AccountControllerIT` against a PostgreSQL Testcontainer
- [ ] README, `docs/decisions.md` and GitHub Actions workflow (`mvn verify`)
 
## Design goals
 
These describe what the finished system will do. They are not implemented yet.
 
- **Double-entry ledger:** every transfer writes paired `DEBIT` / `CREDIT` rows; balances are never edited directly.
- **Concurrency safety:** pessimistic row locks (`SELECT ... FOR UPDATE`), always acquired in ascending account-ID order to prevent deadlocks.
- **Idempotent writes:** an `Idempotency-Key` header makes retries safe; the same key with a different payload is rejected.
- **Immutable audit trail:** a database trigger blocks `UPDATE` and `DELETE` on ledger entries.
- **Pluggable fees:** `STANDARD` and `INSTANT` transfer speeds via the Strategy pattern.
- **Ledger history:** keyset-paginated, filterable by date range.
- **Proof, not claims:** concurrency, deadlock, rollback and immutability behaviour verified by integration tests against real PostgreSQL.
 
## Tech stack
 
| Area | Technology |
|---|---|
| Language / framework | Java 21, Spring Boot 4.1.x (`webmvc`, `data-jpa`, `validation`) |
| Database | PostgreSQL 17, Flyway migrations, `ddl-auto: validate` |
| API docs | Springdoc OpenAPI 3.x (Swagger UI) |
| Testing | JUnit 5, Mockito (`@MockitoBean`), MockMvc, Testcontainers 2, Maven Failsafe (`*IT`) |
| Tooling | Docker Compose, GitHub Actions (`mvn verify`) |
 
## Domain rules
 
- **Currency and precision:** single currency (INR). Amounts use `NUMERIC(19,4)` / `BigDecimal`, `RoundingMode.HALF_UP`; more than 4 decimal places is rejected with `400`.
- **Convention:** `DEBIT` decreases an account balance, `CREDIT` increases it.
- **Invariants:** `SUM(debits) == SUM(credits)` and `SUM(all balances) == 0` after every committed transaction.
- **Account types:** `CUSTOMER` (balance never below 0, no `code`) and `SYSTEM` (looked up by unique `code`; `SYSTEM_FUNDING` may go negative, `SYSTEM_FEE_REVENUE` stays at or above 0).
- **Fees:** the sender pays `amount + fee` (funds are checked against that total). The third ledger entry crediting `SYSTEM_FEE_REVENUE` is written only when `fee > 0`.
- **Rejected:** self-transfers, amounts `<= 0`, more than 4 decimal places, and any account that is `FROZEN` or `CLOSED`.
- **Idempotency:** transfers and deposits both require an `Idempotency-Key` UUID. Only successful (`2xx`) results are stored and replayed; a reused key with a different request fingerprint returns `422`.
- **Database guardrails:** `CHECK` constraints on balances, amounts and fees; a unique key on `(transfer_id, account_id, entry_type)`; an immutability trigger on `ledger_entries`.
 
## Planned transfer flow
 
```mermaid
sequenceDiagram
    participant C as Client
    participant A as TransferService
    participant D as PostgreSQL
    C->>A: POST /api/v1/transfers with Idempotency-Key
    A->>D: INSERT idempotency key ON CONFLICT DO NOTHING
    alt key already completed
        D-->>A: existing record
        A-->>C: replay stored response
    else new key
        A->>D: SET LOCAL lock_timeout
        A->>D: SELECT FOR UPDATE on accounts sorted by id
        A->>A: check funds for amount plus fee, compute fee
        A->>D: INSERT transfer and 2 or 3 ledger entries, update balances
        A->>D: store response, COMMIT
        A-->>C: 201 Created
    end
```
 
## Planned package structure
 
```text
financial-ledger-api/
├── docker-compose.yml
├── pom.xml
├── docs/                       architecture and decision log
└── src/
    ├── main/java/com/swapnil/ledger/
    │   ├── account/            accounts, locking lookup
    │   ├── transfer/           transfers and deposits
    │   ├── ledger/             immutable entries, keyset history
    │   ├── idempotency/        idempotency records
    │   ├── fee/                strategy-pattern fees
    │   └── common/             exceptions (RFC 7807 ProblemDetail), DTOs
    ├── main/resources/db/migration/   Flyway V1 to V5
    └── test/                   unit tests and *IT integration tests
```
 
Migrations are added in the order they are needed: `V1` accounts, `V2` transfers and ledger entries, `V3` system accounts, `V4` immutability trigger, `V5` idempotency records.
 
## Getting started
 
**Prerequisites:** JDK 21, Docker with Docker Compose, Maven (or the included `./mvnw` wrapper).
 
```bash
git clone https://github.com/<your-username>/financial-ledger-api.git
cd financial-ledger-api
 
# start PostgreSQL
docker compose up -d
 
# run the application
./mvnw spring-boot:run
```
 
At this stage the application should start and Flyway should apply `V1__create_accounts.sql`, creating the `accounts` table. There are no REST endpoints yet.
 
To check the table, use the service name, user and database from `docker-compose.yml`:
 
```bash
docker compose exec <db-service> psql -U <user> -d <database> -c "\d accounts"
```
 
Database credentials in `docker-compose.yml` are for local development only. Never commit real secrets.
 
**Tests:** `mvn verify` will run unit tests (Surefire) and integration tests (`*IT`, Failsafe with Testcontainers) as they are added in Milestones 1 to 3.
 
## Roadmap
 
| Milestone | Target |
|---|---|
| 1. Foundation & accounts | Nov 16 to Dec 3, 2026 |
| 2. Double-entry core | Dec 4 to Dec 12, 2026 |
| 3. Concurrency proof suite | Dec 13 to Dec 20, 2026 |
| 4. Idempotency & fees | Mid-Jan to Jan 25, 2027 |
| 5. Pagination & packaging | Jan 25 to Jan 31, 2027 |
 
Dates are targets and may move around exams.
 
## Decision log
 
Design trade-offs are recorded in [`docs/decisions.md`](docs/decisions.md):
 
- **ADR-001:** pessimistic locking with global ID ordering and a transaction-local lock timeout
- **ADR-002:** system accounts keep double-entry complete (deposits and fees)
- **ADR-003:** atomic idempotency with a native `ON CONFLICT DO NOTHING` insert
- **ADR-004:** keyset pagination by `id`, not `(created_at, id)`
 
## Known limitations and out of scope
 
- **System-account hot rows:** every deposit locks `SYSTEM_FUNDING`, and every fee-bearing transfer locks `SYSTEM_FEE_REVENUE`, so those operations serialize under heavy load. Possible fixes: shard system accounts into hash-selected buckets, or derive system balances asynchronously from ledger entries.
- **Out of scope:** authentication and authorization, multi-currency conversion, and transfer reversals (a reversal would be a new compensating transfer, never an edit of ledger history).
 
## Author
 
Built by **Swapnil Narge** as a hands-on backend engineering project.
 
## License
 
To be added.
 
