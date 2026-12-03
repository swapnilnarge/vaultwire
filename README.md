# VaultWire: Double-Entry Ledger & Wallet API

A Spring Boot backend that moves money correctly under concurrency: no lost updates, no double-spends, and an audit trail that can't be edited.

**Status:** in development (Milestone 1: foundation). API endpoints are not built yet.

## Tech stack
Java 21, Spring Boot 4.1.x, PostgreSQL 17, Flyway, JUnit 5, Testcontainers, Docker Compose
![Flyway](https://img.shields.io/badge/Flyway-migrations-CC0200?style=flat-square)
![JUnit 5](https://img.shields.io/badge/JUnit-5-25A162?style=flat-square)
![Testcontainers](https://img.shields.io/badge/Testcontainers-integration%20tests-3DDC84?style=flat-square)

## Done so far
- [x] Project setup (`pom.xml`)
- [x] PostgreSQL via Docker Compose
- [x] `V1` migration: accounts table with `CHECK` constraints

## Planned
- Double-entry transfers with immutable ledger rows
- Row locking in a fixed order to prevent deadlocks
- Idempotent requests via `Idempotency-Key`
- Concurrency tests against real PostgreSQL

## Run locally
Requires JDK 21 and Docker.

    docker compose up -d
    ./mvnw spring-boot:run

The app should start and Flyway should create the `accounts` table.

## Author
Swapnil Narge
