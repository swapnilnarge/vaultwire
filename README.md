<h1 align="center">VaultWire</h1>

<p align="center"><b>Double-Entry Ledger &amp; Wallet API</b></p>

<p align="center">
  A Spring Boot backend that moves money correctly under concurrency:<br>
  no lost updates, no double-spends, and an audit trail that can't be edited.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/status-in%20development-yellow?style=flat-square" alt="Status" />
  <img src="https://img.shields.io/badge/milestone-1%20of%205-8B5CF6?style=flat-square" alt="Milestone" />
  <img src="https://img.shields.io/badge/Java-21-orange?style=flat-square" alt="Java 21" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.1.x-6DB33F?style=flat-square" alt="Spring Boot 4.1" />
  <img src="https://img.shields.io/badge/PostgreSQL-17-336791?style=flat-square" alt="PostgreSQL 17" />
</p>

<p align="center">
  <a href="https://skillicons.dev"><img src="https://skillicons.dev/icons?i=java,spring,postgres,docker,maven" alt="Tech stack" /></a>
</p>

---

## 🚧 Status

**In development (Milestone 1: foundation).** API endpoints are not built yet.

| Milestone | Scope | Status |
|:--|:--|:--:|
| 1. Foundation & accounts | Setup, PostgreSQL, `V1` migration, Account API | 🚧 |
| 2. Double-entry core | Transfers, deposits, immutable ledger | ⬜ |
| 3. Concurrency tests | Race, deadlock and immutability tests | ⬜ |
| 4. Idempotency & fees | `Idempotency-Key`, fee strategies | ⬜ |
| 5. Pagination & packaging | Ledger history, Dockerfile, docs | ⬜ |

**Done so far**
- [x] Project setup (`pom.xml`)
- [x] PostgreSQL via Docker Compose
- [x] `V1` migration: accounts table with `CHECK` constraints

## 🎯 Planned

- Double-entry transfers with immutable ledger rows
- Row locking in a fixed order to prevent deadlocks
- Idempotent requests using an `Idempotency-Key` header
- Concurrency tests against real PostgreSQL

## 🛠 Tech stack

Java 21 · Spring Boot 4.1.x · PostgreSQL 17 · Flyway · JUnit 5 · Testcontainers · Docker Compose

## ▶️ Run locally

Requires JDK 21 and Docker.

```bash
docker compose up -d
./mvnw spring-boot:run
```

The app should start and Flyway should create the `accounts` table.

## 👤 Author

**Swapnil Narge**
