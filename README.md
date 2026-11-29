# VaultWire

**ACID-Compliant Double-Entry Financial Ledger & Wallet API**

![Java](https://img.shields.io/badge/Java-21%20(LTS)-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.x-brightgreen)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-blue)
![Milestone](https://img.shields.io/badge/Current%20Stage-Milestone%201%20(Scaffold)-yellow)

> **Current Stage — Milestone 1 (Project Scaffold):** Only the base Spring Boot 4.1.x Maven project, `.gitignore`, and `docker-compose.yml` are initialized so far. Core domain entities, double-entry transfer logic, concurrency locks, and tests will be built sequentially across Milestones 2–6.

---

## Problem Statement & Design Goals

Naive wallet CRUD implementations mutate balances in place (`balance = balance - 100`), leaving no immutable audit trail and exposing accounts to race conditions or duplicate-request double-spending under concurrent traffic.

**VaultWire** is being designed around four core guarantees:
- **Immutable Double-Entry Ledger:** Balances will be backed by append-only `DEBIT` and `CREDIT` ledger entries inside an atomic `@Transactional` boundary (`SUM(debits) == SUM(credits)`), never in-place balance overwrites.
- **Concurrency & Idempotency Safety:** Concurrent transfers will use database locking (`@Version` optimistic locking / pessimistic row locks) paired with UUID `Idempotency-Key` headers to reject or safely replay duplicate retries.
- **Strategy-Based Fee Engine:** Transfer fee rules (`STANDARD` vs. `INSTANT`) will be decoupled behind a strategy interface so new fee tiers require zero changes to core transfer orchestration.
- **Paginated Audit Querying:** Ledger history will be exposed through `Pageable` endpoints filtered by date range and entry type to keep memory usage bounded.

---

## Tech Stack

- **Runtime & Framework:** Java 21 (LTS), Spring Boot 4.1.x, Spring Data JPA / Hibernate
- **Database & Infrastructure:** PostgreSQL, Docker Compose, Maven Wrapper (`mvnw`)
- **Documentation & Testing (Planned):** Springdoc OpenAPI (Swagger UI), JUnit 5, Mockito, MockMvc, Testcontainers

---

## Build Milestones

- [ ] **Milestone 1 — Project Scaffold & Local DB:** Initialize Spring Boot 4.1.x project, configure `docker-compose.yml` for PostgreSQL, and verify clean application startup.
- [ ] **Milestone 2 — Domain Model & Schema:** Create `Wallet`, `LedgerEntry`, and `IdempotencyRecord` entities with double-entry constraints.
- [ ] **Milestone 3 — Atomic Transfer & Locking Engine:** Implement `@Transactional` double-entry transfers, database locking, `Idempotency-Key` handling, and Strategy-based fees.
- [ ] **Milestone 4 — REST Controllers & Paginated Ledger API:** Expose wallet, transfer, and filtered `Pageable` ledger endpoints with Swagger UI docs.
- [ ] **Milestone 5 — Concurrency & Integration Tests:** Verify double-spend prevention and idempotent retries under parallel requests using JUnit 5 and MockMvc.
- [ ] **Milestone 6 — Read-Only Audit Summarizer (Optional):** Add a rate-limited Spring AI 2.0 endpoint (`GET /api/accounts/{id}/audit-summary`) for plain-English ledger anomaly summaries.

---

## Local Setup (Milestone 1)

1. **Clone the repository**
   ```bash
   git clone [https://github.com/swapnilnarge/vaultwire.git](https://github.com/swapnilnarge/vaultwire.git)
   cd vaultwire
