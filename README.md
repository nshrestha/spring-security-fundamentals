# Spring Boot Banking Application

This repository is evolving from a Spring Security fundamentals application into an event-driven banking platform.

## Modules

- `banking-common`: shared API and event contracts
- `api-gateway`: Spring Cloud Gateway route for all HTTP services
- `auth-service`: customer registration, login, and JWT issuance
- `user-service`: customer profile records
- `employee-service`: employee records and internal employee APIs
- `account-service`: bank account and balance records
- `transaction-service`: idempotent transfer ledger and Kafka events
- `notification-service`: transaction event consumer
- `frontend/angular`: Angular dashboard and login shell

The original `spring-security-fundamentals` directory is retained as a reference and is no longer part of the Maven reactor. Its Maven wrapper remains available for the commands below.

## Local infrastructure

1. Copy `.env.example` to `.env` and replace development defaults.
2. Start PostgreSQL and Kafka:

   ```powershell
   docker compose up -d postgres kafka
   ```

3. Build and test the Java modules:

   ```powershell
   .\spring-security-fundamentals\mvnw.cmd -f pom.xml test
   ```

4. Start the backend modules and Angular development server:

   ```powershell
   docker compose up -d
   cd frontend\angular
   npm install
   npm start
   ```

The infrastructure exposes PostgreSQL on port `5432` and Kafka on port `9092`. PostgreSQL is initialized with separate databases for auth, users, accounts, transactions, and notifications.

### Frontend status

Sign in or register at http://localhost:4200/ to view the dashboard. Account creation, balances, and transfers use fictional browser-only data; no banking API requests are made. Changes reset when you leave or reload the dashboard.

The Angular development server proxies `/api` requests to the gateway on port `8080`. Registration and sign-in call the auth service. The access token is kept in memory and the refresh token in `sessionStorage`; the HTTP interceptor attaches the bearer token and refreshes once on `401`. Sign-out calls `POST /api/v1/auth/logout`, which revokes the refresh-token family. Refresh tokens rotate on every use, and reusing a rotated token revokes the whole family.

Account and transaction services use Flyway migrations and `ddl-auto: validate`. Transfers are stored as `PENDING` and published to the `banking.transactions` Kafka topic after commit. The account service applies each event at most once and publishes the result to `banking.settlements`; the transaction service then moves the transfer to `COMPLETED` or `REJECTED`. Reusing an idempotency key with a different body returns `409`.

Dev databases created by the earlier `ddl-auto: update` setup do not match the new Flyway schema. Reset them with `docker compose down -v` before running the services.

The dashboard still uses simulated data. The gateway does not yet enforce JWTs on banking routes, and account ownership checks are not implemented. Do not use this application for real banking. Run `npm test` and `npm run build` from `frontend/angular` to verify the frontend.

### Employee API

The employee API is owned by `employee-service` on port `8086` and routed through the API gateway on port `8080`. Register or sign in through the auth service to obtain an access token, then call:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/employees -Headers @{ Authorization = "Bearer $accessToken" }
Invoke-RestMethod http://localhost:8080/api/v1/employees/1 -Headers @{ Authorization = "Bearer $accessToken" }
```

## API documentation

With the services running, open Swagger UI at:

| Service | Swagger UI |
| --- | --- |
| Gateway | http://localhost:8080/swagger-ui/index.html |
| Auth | http://localhost:8081/swagger-ui/index.html |
| Users | http://localhost:8082/swagger-ui/index.html |
| Accounts | http://localhost:8083/swagger-ui/index.html |
| Transactions | http://localhost:8084/swagger-ui/index.html |
| Notifications | http://localhost:8085/swagger-ui/index.html |

Each service exposes its OpenAPI JSON at `/v3/api-docs`. The gateway UI describes the gateway itself; it does not aggregate downstream specifications. The notification service currently has no business HTTP endpoints.

The employee service validates bearer access tokens for employee endpoints. The gateway and user, account, and transaction APIs do not yet enforce JWT authentication or ownership checks consistently, and transfers are not production-ready. Documentation endpoints are publicly accessible; restrict access appropriately outside local development.

## Technology baseline

- Java 25
- Spring Boot 4.2
- Maven multi-module build
- PostgreSQL 17
- Kafka with KRaft
- Docker Compose
