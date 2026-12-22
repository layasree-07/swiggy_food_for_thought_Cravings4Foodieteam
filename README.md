# Students Corner | Secure integration candidate

**Independent Swiggy-inspired student food-ordering prototype. Not officially associated with Swiggy.**

## Status / honesty
This archive is a **more complete implementation candidate**, NOT a tested, production-approved deployment. It was generated without access to Maven/Docker/MySQL execution. Build, security testing, actual deployment and full end-to-end verification are **still required**. Do not publish to the public internet before testing and hardening. The previous `students_corner` schema may have a foreign-key issue: this edition uses a separate `students_corner_secure` database to avoid modifying your other data.

## Features implemented in source
- Single Spring Boot server hosts vanilla HTML/CSS/JS frontend and JSON REST APIs (same origin).
- Student registration/login (BCrypt), restaurant demo login (BCrypt), random expiring bearer sessions with SHA-256 hashes stored in MySQL. Role and owner checks on server; logout revokes token.
- Five seeded restaurants and 25 confirmed menu items in `DEMO_MODE=true`; public verified menus only.
- Restaurant edit/add/unpublish/verify menu workflow and private image uploads (PNG/JPEG, maximum 3 MB), no OCR. Editing an item returns it to unverified until confirmed.
- Server-calculated cart, single-restaurant restrictions, persisted orders and price/item snapshots, order history, order status updates.
- Server-generated ETA, 15-minute grace, 10% credit capped at ₹30, 30-day wallets, backend-controlled demo delay, duplicate award protection, one-time/partial redemption protected by database row locks.
- Multi-stage Dockerfile, MySQL Docker Compose, environment-based secrets, non-root Java container.

## Demo accounts (only with DEMO_MODE=true)
- Student: `student@studentscorner.demo` / `Student@123`
- Restaurant: `restaurant@studentscorner.demo` / `Restaurant@123`

**NEVER enable demo mode on a public/production deployment.** Seeding deliberately uses known passwords. Register new student accounts with 10+ character passwords. Restaurant self-registration is intentionally disabled: restaurant managers require provisioning by an administrator. The Demo restaurant manager owns all five seeded restaurants.

## Setup on your Windows laptop (existing MySQL & Java 17/Maven)
1. Do NOT replace an existing working repository. Extract to a new directory and review changes for merging.
2. In a MySQL session: `CREATE DATABASE IF NOT EXISTS students_corner_secure;` then `exit;`.
3. From PowerShell at the extracted repo root: `$env:DB_USER='root'`; `$env:DB_PASSWORD=Read-Host 'MySQL password'`; `$env:DEMO_MODE='true'`.
4. `cd backend` then `mvn clean test` followed by `mvn spring-boot:run`.
5. Open **http://localhost:8080/** (one Spring Boot process serves the website; no double-click or Live Server necessary).
6. For production, use `DEMO_MODE=false`, a dedicated restricted DB account, TLS reverse proxy, backups, monitoring, hardened schema migrations, and deployment smoke/integration tests.

## Docker Compose candidate (requires Docker)
1. Copy `.env.example` to `.env` and replace **both** passwords with long, different random secrets.
2. Keep `DEMO_MODE=true` for local judging/demo only.
3. From the project root: `docker compose up --build -d`.
4. Open `http://localhost:8080/`. Check with `docker compose logs -f web`.
5. Use HTTPS and production secrets before any public exposure. No hosted URL has been created.

## Main API
- POST `/api/auth/register`, `/api/auth/login`, `/api/auth/logout`; GET `/api/auth/me`
- GET `/api/restaurants`, `/api/restaurants/{id}/menu`
- GET `/api/restaurant/my`, `/api/restaurant/{id}/menu`; POST `/api/restaurant/{id}/menu`, `/api/restaurant/{id}/menu/{itemId}/verify`, `/api/restaurant/{id}/menu/upload`; PUT `/api/restaurant/{id}/menu/{itemId}`
- POST `/api/checkout/quote` and `/api/orders`; GET `/api/orders`, `/api/orders/{id}`, `/api/wallet`
- GET `/api/restaurant/orders`; POST `/api/restaurant/orders/{id}/status`

Order basket example: `{"restaurantId":1,"items":[{"itemId":1,"quantity":2}],"applyCredits":true}`. Authorized requests use `Authorization: Bearer TOKEN` header. Server-side identities/prices are never accepted from client totals.

## Limitations / to complete before final sign-off
- **No passing test run has been recorded.** Must compile, run three end-to-end workflows and fix any failures.
- No real payment, GPS tracking, OCR, image extraction or production notifications.
- UI uses CSS and emoji rather than external food photographs; no designated admin console, reset-demo API or hosted service.
- JPA `ddl-auto=update` is prototype configuration, not safe production migration management. Use versioned migrations for production.
- Basic auth endpoint has no rate-limiting or email verification. Token currently resides in JS memory and disappears on page reload by design; production requires further threat modeling, monitoring, automated security scans and penetration testing.
- Credit issuance and status mutation need concurrency tests, and frontend error/empty states need review; final acceptance criteria from prompt are **not yet all satisfied**.

## GitHub
Original user repository: `https://github.com/layasree-07/students-corner`. No changes made to that remote. Preserve history, review diffs, and obtain explicit permission before pushing.
