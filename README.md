# Fanpay

Fanpay is a Spring Boot microservices playground for a digital wallet and payments flow. The platform is split into small services that communicate through HTTP, Kafka, PostgreSQL, and shared domain event contracts.

## What's inside

| Module | Purpose | Port |
|---|---|---:|
| `gateway` | API gateway that routes public requests to backend services | `8080` |
| `identity-service` | Authentication and identity management | `8081` |
| `wallet-service` | Wallet/account balance flows | `8082` |
| `transaction-service` | Transaction orchestration and cross-service calls | `8083` |
| `notification-service` | Kafka-driven notification delivery and email sending | `8084` |
| `fanpay-events` | Shared domain event types and Kafka topic constants | n/a |

## Platform architecture

```mermaid
flowchart TB
  Client[Client / API consumer] --> Gateway[Gateway :8080]
  Gateway --> Identity[identity-service :8081]
  Gateway --> Wallet[wallet-service :8082]
  Gateway --> Transaction[transaction-service :8083]

  Identity --> K[(Kafka :9092)]
  Wallet --> K
  Transaction --> K
  K --> Notification[notification-service :8084]

  Identity --> PG1[(PostgreSQL :5433)]
  Wallet --> PG2[(PostgreSQL :5434)]
  Transaction --> PG3[(PostgreSQL :5435)]
  Notification --> PG4[(PostgreSQL :5436)]
  Notification --> MailDev[(MailDev SMTP :1025 / UI :1080)]
```

## Local infrastructure

The repository includes `docker-compose.yml` for shared development services:

- PostgreSQL for each service
- Kafka broker
- Kafka UI at `http://localhost:8090`
- MailDev at `http://localhost:1080`

## Prerequisites

- Java 17
- Maven
- Docker and Docker Compose
- A local `JWT_SECRET` environment variable for services that require it

## Quick start

1. Start the shared infrastructure:

   ```powershell
   docker compose up -d
   ```

2. Run the services you need from each module directory:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

3. Open the relevant service or tools:
   - Gateway: `http://localhost:8080`
   - Kafka UI: `http://localhost:8090`
   - MailDev UI: `http://localhost:1080`

## Service notes

- `identity-service` provides auth flows and publishes events to Kafka.
- `wallet-service` handles wallet state and consumes/publishes domain events.
- `transaction-service` coordinates transaction flows, uses OpenFeign, and publishes events.
- `notification-service` consumes Kafka events, persists notification state, and sends email via MailDev/SMTP.
- `fanpay-events` keeps shared event names and topic constants aligned across modules.

## Tests

Most modules include Spring Boot test scaffolding. The notification service has the most detailed testing notes in:

- `notification-service/TESTING.md`

Typical module-level test command:

```powershell
.\mvnw.cmd test
```

## Documentation

- `notification-service/NOTIFICATION_SERVICE_OVERVIEW.md`
- `notification-service/EMAIL_SERVICE_FLOW.md`
- `notification-service/TESTING.md`

## Notes

- Service ports and database URLs are configured for local development.
- The project is still evolving, so the docs inside each module are the best source of truth for service-specific behavior.
