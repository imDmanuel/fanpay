# Notification Service Overview

This document explains how the `notification-service` works: architecture, end-to-end flow, fan-out vs routing, and extension points. For a step-by-step walkthrough of the email path, see [EMAIL_SERVICE_FLOW.md](./EMAIL_SERVICE_FLOW.md).

## Purpose and role

The notification microservice is **event-driven**: it listens for domain events on Kafka, decides **what** to send (email today), **persists** each attempt in PostgreSQL, and **delivers** via channel handlers. It does not expose business HTTP APIs for sending mail; its main entry point is Kafka consumption.

Design goal: separate three concerns:

| Concern | Layer | Question answered |
|--------|--------|---------------------|
| Something happened | `event/` + `consumer/` | What event is this? |
| What to send | `NotificationPlan` | Which channel, template, recipient data? |
| How to deliver | `core/` + `email/` | Persist, dispatch, render, SMTP |

## Package map

| Package | Responsibility |
|---------|----------------|
| `consumer` | Kafka listeners (thin adapters) |
| `dto` | Deserialized event payloads |
| `event` | Event → `NotificationPlan` mapping |
| `core` | Orchestration, DB, channel dispatch |
| `email` | Templates + JavaMail |
| `config` | Kafka error handling / DLT |

Stack: Spring Boot Web, Kafka, JPA/PostgreSQL, JavaMail.

## Where it sits in the platform

```mermaid
flowchart TB
  subgraph producers [Event producers]
    IS[identity-service]
    TS[transaction-service]
  end

  subgraph infra [Infrastructure - docker-compose]
    K[(Kafka :9092)]
    PG[(postgres-notification :5436)]
    MD[MailDev SMTP :1025 / UI :1080]
  end

  subgraph ns [notification-service :8084]
    C[consumer]
    S[NotificationService]
    DB[(notifications table)]
    E[email channel]
  end

  IS -->|outbox relay| K
  TS -->|outbox relay| K
  K -->|user.registered deposit.* transfer.*| C
  C --> S
  S --> DB
  S --> E
  E --> MD
```

**Wired today:**

| Event | Topic | Emails |
|-------|-------|--------|
| `UserRegistered` | `user.registered` | 1 welcome |
| `DepositCompleted` | `deposit.completed` | 1 deposit confirmation |
| `DepositFailed` | `deposit.failed` | 1 deposit failure (includes reason) |
| `TransferCompleted` | `transfer.completed` | 2 (sent + received; fan-out in handler) |
| `TransferFailed` | `transfer.failed` | 1 failure email to sender only |

Upstream: identity and transaction services use transactional outbox + `OutboxEventRelay` (5s poll).

## End-to-end flow (UserRegistered)

```mermaid
sequenceDiagram
  participant Kafka as Kafka user.registered
  participant Consumer as UserRegisteredEventConsumer
  participant Service as NotificationService
  participant Router as NotificationEventRouter
  participant Handler as UserRegisteredNotificationEventHandler
  participant Repo as NotificationRepository
  participant Dispatcher as NotificationDispatcher
  participant Email as EmailNotificationService
  participant Renderer as DefaultEmailTemplateRenderer
  participant Provider as JavaMailEmailProvider
  participant SMTP as MailDev :1025

  Kafka->>Consumer: UserRegisteredEvent JSON
  Consumer->>Service: handle(event)
  Service->>Router: route(event)
  Router->>Handler: plan(event)
  Handler-->>Service: List NotificationPlan

  loop each plan
    Service->>Repo: duplicate check
    alt not duplicate
      Service->>Repo: save PENDING
      Service->>Repo: save PROCESSING
      Service->>Dispatcher: dispatch
      Dispatcher->>Email: send
      Email->>Renderer: render(plan)
      Email->>Provider: send(EmailMessage)
      Provider->>SMTP: SimpleMailMessage
      Service->>Repo: save SENT + sentAt
    else duplicate
      Service-->>Service: skip
    end
  end
```

### Flow steps

1. **Kafka entry** — `UserRegisteredEventConsumer` listens on `user.registered`, forwards to `NotificationService.handle(event)`.
2. **Event routing** — `NotificationEventRouter` finds the handler whose `eventClass()` matches the event; handler returns `List<NotificationPlan>`.
3. **Core orchestration** — For each plan: idempotency check → persist `PENDING` → `PROCESSING` → dispatch → `SENT` or `FAILED`.
4. **Channel dispatch** — `NotificationDispatcher` looks up `NotificationChannelHandler` by `notification.getChannel()`.
5. **Email** — `EmailNotificationService` renders via `DefaultEmailTemplateRenderer`, sends via `JavaMailEmailProvider` → MailDev.

### Configuration (local)

| Resource | Value |
|----------|--------|
| Service port | 8084 |
| PostgreSQL | `localhost:5436` / `notification_db` |
| Kafka | `localhost:9092`, group `notification-service` |
| SMTP | `localhost:1025` (MailDev) |
| Mail UI | http://localhost:1080 |
| Kafka UI | http://localhost:8090 |

**Kafka JSON types:** `application.yml` only sets shared deserializer settings (`JsonDeserializer`, trusted packages). Each `@KafkaListener` declares its own `spring.json.value.default.type` so every topic maps to the correct DTO (no producer type headers required).

## Fan-out vs routing (important)

These are **two different steps**. The router does **not** fan out to channels.

| Step | Component | What it decides |
|------|-----------|-----------------|
| **Event routing** | `NotificationEventRouter` | Which `NotificationEventHandler` understands this event type |
| **Fan-out (definition)** | `NotificationEventHandler.plan()` | How many notifications to create (list of plans, each with a `channel`) |
| **Fan-out (execution)** | `NotificationService.handle()` | Loop: one `handlePlan()` per plan |
| **Channel dispatch** | `NotificationDispatcher` | For **one** plan, which `NotificationChannelHandler` to call |

```mermaid
flowchart TB
  E[One Kafka event] --> R[NotificationEventRouter]
  R --> H[One NotificationEventHandler]
  H --> P1[Plan: EMAIL]
  H --> P2[Plan: SMS]
  H --> P3[Plan: PUSH]
  P1 --> NS[NotificationService loop]
  P2 --> NS
  P3 --> NS
  NS --> D[NotificationDispatcher per plan]
  D --> E1[EmailNotificationService]
  D --> S1[SmsNotificationService - future]
  D --> P1h[PushNotificationService - future]
```

### Where fan-out happens

1. **Declared** in `NotificationEventHandler.plan()` — return multiple `NotificationPlan` objects with different `NotificationChannel` values.
2. **Executed** in `NotificationService` — `for (NotificationPlan plan : plans) { handlePlan(plan); }`.
3. **Channel picked** per plan in `NotificationDispatcher` — `handlers.get(notification.getChannel())`.

### What exists today

- `UserRegistered`, `DepositCompleted`, `DepositFailed`, and `TransferFailed` handlers return one email plan each.
- `TransferCompleted` handler returns **two** plans (sender + receiver) from one Kafka message.
- `TransferFailed` notifies the sender only (one plan per Kafka message).
- Only `EmailNotificationService` is registered.

### Example (future): email + SMS on registration

```java
return List.of(
  new NotificationPlan(..., NotificationChannel.EMAIL, ...),
  new NotificationPlan(..., NotificationChannel.SMS, ...)
);
```

Router still picks one handler. The service loop runs twice. Dispatcher routes each plan to the matching channel handler.

## Idempotency

Duplicate key: `(userId, channel, eventType, referenceId)`.

Skips send if a row already exists. For welcome email, `referenceId` is typically the user id (one welcome email per user).

**Reference IDs:** `DepositCompleted` and `DepositFailed` use `transactionId`. `TransferCompleted` uses `transferId` (= `transfer_group_id` shared by sender/receiver ledger rows) with `:sent` / `:received` suffixes (via `TransferReferenceIds`) so both parties get distinct idempotent keys. `TransferFailed` uses the same `transferId` (sender only).

**Shared constants:** Event type strings and Kafka topic names live in the `fanpay-events` module (`FanpayEventType`, `FanpayKafkaTopics`). DTOs remain per-service with aligned JSON shapes.

## Kafka resilience

`KafkaConfig` provides 3 retries (1s backoff) and dead-letter topics `{originalTopic}.DLT` (e.g. `user.registered.DLT`).

## Extension points

| Goal | What to add |
|------|-------------|
| New event | DTO + `NotificationEventHandler` + `@KafkaListener` consumer |
| New channel | `NotificationChannel` enum value + `NotificationChannelHandler` |
| Multiple messages per event | Return multiple `NotificationPlan` from one handler |

## Testing

See [TESTING.md](./TESTING.md). Run from `notification-service`:

```powershell
.\mvnw.cmd test
```

## Related docs

- [EMAIL_SERVICE_FLOW.md](./EMAIL_SERVICE_FLOW.md) — detailed email pipeline and class responsibilities
- [TESTING.md](./TESTING.md) — test layers and commands
