# Agent Instructions

## Project overview

This is a fullstack event-driven banking application built with modern microservices technologies.

The repository plans and implements the following:

- A Maven multi-module banking platform.
- `spring-security-fundamentals` as the existing migration and HTTP lifecycle baseline.
- Independent API gateway, auth, user, account, transaction, and notification services.
- An Angular dashboard with registration, login, logout, account overview, and transaction history.
- JWT access tokens and rotated refresh tokens.
- Kafka for asynchronous domain-event propagation.
- Email and SMS notification adapters.
- OpenAPI/Swagger for HTTP APIs.
- PostgreSQL with Hibernate ORM.
- Docker Compose for local infrastructure and application orchestration.

## Technology stack

- Framework: Spring Boot 4.2
- Runtime: Open JDK 25
- Languages: Java and TypeScript 5.x
- Database: PostgreSQL 17
- ORM: Hibernate
- Authentication: Spring Security, JWT access tokens, and refresh-token rotation
- API gateway: Spring Cloud Gateway or an approved gateway implementation
- Messaging: Apache Kafka with KRaft
- Frontend: Angular
- Styling: Tailwind CSS v4
- Containers: Docker Compose
- API documentation: OpenAPI/Swagger
- Testing: JUnit, Spring Test, MockMvc/WebTestClient, and Testcontainers

## Architecture

### Module layout

- `banking-common`: shared API/error contracts, domain-event envelope, correlation headers, and DTO conventions.
- `spring-security-fundamentals`: existing learning application; preserve it until replacement services are verified.
- `api-gateway`: centralized routing, CORS, JWT validation, rate limiting, and route policies.
- `auth-service`: users, credentials, roles, login, logout, access tokens, refresh-token rotation, and revocation.
- `user-service`: customer profile and KYC-style application data.
- `account-service`: accounts, balances, ownership, account lifecycle, and account events.
- `transaction-service`: deposits, withdrawals, transfers, idempotency, transaction history, and transaction events.
- `notification-service`: Kafka consumers and email/SMS notification delivery.
- `frontend/angular`: Angular dashboard and typed API integration.

### Database rules

- Give every domain service an independently managed PostgreSQL database.
- Use Flyway migrations for schema changes.
- Do not share Hibernate entities or repositories across service boundaries.
- Do not join tables owned by another service.
- Use service APIs or Kafka events for cross-service data.
- Use integer minor units or `BigDecimal` for money values.
- Account operations must preserve balance and overdraft invariants.

### API rules

- Use versioned REST routes such as `/api/v1/...`.
- Return consistent success and error response structures.
- Use `X-Correlation-ID` across gateway, services, Kafka events, and logs.
- Return appropriate `401`, `403`, `404`, `409`, and `422` responses.
- Reject unauthenticated protected requests at the gateway or resource server.
- Validate all request DTOs and enforce ownership checks.
- Use idempotency keys for money movement operations.
- Never log passwords, Authorization headers, access tokens, refresh tokens, session identifiers, or sensitive personal data.

### Event rules

- Kafka topics and event schemas are service contracts.
- Use versioned event types and a stable event envelope.
- Publish events only after successful transaction persistence.
- Preserve event IDs or idempotency keys for duplicate detection.
- Notification consumers must support retry and dead-letter handling.
- Do not use Kafka when a request requires a synchronous, authoritative answer.

### Security rules

- Never commit credentials or private keys.
- Use environment variables or secret managers for runtime configuration.
- Store passwords using BCrypt or an approved stronger password encoder.
- Rotate refresh tokens and revoke refresh-token families on reuse or logout.
- Keep JWT lifetimes short and rotate signing keys safely.
- Use method-level authorization for sensitive operations in addition to route authorization.
- CSRF can remain disabled for a bearer-token API, but browser cookie authentication requires an explicit CSRF strategy.
- Demo-only HTTP Basic credentials must not be reused in banking modules.

## Coding standards

### Java

- Use Java 25 and Spring Boot 4.2.
- Follow package boundaries and single-responsibility service design.
- Use constructor injection.
- Use records for immutable DTO and event contracts where appropriate.
- Use validation annotations on API request DTOs.
- Use dedicated domain exceptions and centralized HTTP exception mapping.
- Keep controllers thin; place business rules in services and domain components.
- Keep Kafka publishers and notification adapters replaceable and testable.

### Angular

- Use TypeScript 5.x and Angular's supported patterns.
- Use Tailwind CSS v4 for layout and styling.
- Store API integration in typed services.
- Implement route guards for protected dashboard routes.
- Refresh expired access tokens through a centralized interceptor.
- Clear authentication state on logout or refresh-token failure.
- Keep secrets out of frontend source.

### Testing

- Prefer tests that cover behavior rather than implementation details.
- Add unit tests for domain calculations and authorization rules.
- Add MockMvc or WebTestClient tests for HTTP contracts.
- Add Spring integration tests for persistence and Kafka behavior.
- Use Testcontainers for PostgreSQL and Kafka integration tests.
- Run the smallest relevant test suite first, then the full Maven reactor.
- Run Angular unit tests and builds for UI changes.

## Local commands

Build and test the Java reactor:

```powershell
.\spring-security-fundamentals\mvnw.cmd -f pom.xml test
```

Validate and start local infrastructure:

```powershell
docker compose config
docker compose up -d postgres kafka
```

## Implementation sequence

Complete work in this order:

1. Platform foundation and shared modules.
2. Authentication and identity.
3. User, account, and transaction domains.
4. Kafka events and notification delivery.
5. API gateway routing and security.
6. Angular MVP.
7. OpenAPI, tests, health, metrics, tracing, and Docker operations.
8. End-to-end verification and documentation.

Do not begin the next major module until the current module has passing focused tests and a documented API contract.
