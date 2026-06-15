# Notification Service Overview

This document explains how the `notification-service` works after the Phase 1–6 refactor: multi-channel delivery, typed Kafka ingress, per-channel content, resilience, REST/SSE APIs, and extension points.

## Purpose and role

The notification microservice is **event-driven**: it listens for domain events on Kafka, plans **what** to send across **EMAIL**, **IN_APP**, and **PUSH** channels, **persists** each attempt in PostgreSQL, and **delivers** via channel handlers. It also exposes REST APIs for the in-app inbox, SSE streaming, and device token registration.

Design goal: separate four concerns:

| Concern | Layer | Question answered |
|--------|--------|-------------------|
| Something happened | `kafka/` + `dto/` | What event is this? |
| What to send | `core/NotificationService` | Which channels, template, recipient, expiry? |
| Channel content | `email/`, `inapp/`, `push/` renderers | Per-channel title, body, deep link at send time |
| How to deliver | `core/` + channel packages | Persist, dispatch, channel-specific send |

## Package map

| Package | Responsibility |
|---------|----------------|
| `kafka` | Typed Kafka listeners (one method per topic) |
| `dto` | Deserialized event payloads |
| `planning` | `ExpiryRules` (channel TTL) |
| `content` | Shared `NotificationContent`, `NotificationTemplateKey`, `PayloadDeserializer` |
| `core` | `NotificationService` planning + orchestration, DB, dispatch, retry |
| `email` | JavaMail delivery with Spring Retry + email content renderer |
| `inapp` | DB persistence + SSE publisher + REST inbox API + in-app content renderer |
| `push` | Device tokens + mock push provider + push content renderer |
| `config` | Kafka error handling, retry, Jackson |

Stack: Spring Boot Web, Kafka, JPA/PostgreSQL, JavaMail, SSE.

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

  subgraph clients [Clients]
    GW[API Gateway :8080]
    APP[Web / mobile app]
  end

  subgraph ns [notification-service :8084]
    KC[NotificationKafkaConsumer]
    S[NotificationService]
    DB[(notifications + device_tokens)]
    D[NotificationDispatcher]
    E[Email]
    I[InApp + SSE]
    PU[Mock Push]
  end

  IS -->|outbox relay| K
  TS -->|outbox relay| K
  K -->|user.registered deposit.* transfer.*| KC
  KC -->|onXxx typed| S
  S --> DB
  S --> D
  D --> E
  D --> I
  D --> PU
  E --> MD
  APP --> GW
  GW -->|/api/v1/notifications/**| I
```

## Channels and fan-out

| Event | Topics | Plans per user | Channels |
|-------|--------|----------------|----------|
| `UserRegistered` | `user.registered` | 1 | EMAIL + IN_APP |
| `DepositCompleted` | `deposit.completed` | 1 | EMAIL + IN_APP + PUSH |
| `DepositFailed` | `deposit.failed` | 1 | EMAIL + IN_APP + PUSH |
| `TransferCompleted` | `transfer.completed` | 2 users | EMAIL + IN_APP + PUSH each (6 plans total) |
| `TransferFailed` | `transfer.failed` | 1 (sender) | EMAIL + IN_APP + PUSH |

`NotificationService` expands one logical notification into per-channel plans with channel-specific `expiresAt` from `ExpiryRules`.

## Per-channel content renderers

Each channel owns its renderer — no shared facade with a `channel` switch:

| Channel | Interface | Implementation |
|---------|-----------|----------------|
| EMAIL | `EmailNotificationContentRenderer` | `DefaultEmailNotificationContentRenderer` |
| IN_APP | `InAppNotificationContentRenderer` | `DefaultInAppNotificationContentRenderer` |
| PUSH | `PushNotificationContentRenderer` | `DefaultPushNotificationContentRenderer` |

Shared types live in `content/`: `NotificationContent`, `NotificationTemplateKey`, and `PayloadDeserializer` (JSON payload → event DTO).

Channel handlers inject their own renderer and call `render(templateKey, payload)` at send time. EMAIL and PUSH re-render on retry from stored `templateKey + payload`; IN_APP persists rendered `title`/`body`/`deepLink` for the inbox.

## End-to-end flow

```mermaid
sequenceDiagram
  participant Kafka
  participant Consumer as NotificationKafkaConsumer
  participant Service as NotificationService
  participant Delivery as NotificationDeliveryService
  participant Repo as NotificationRepository
  participant Dispatcher as NotificationDispatcher
  participant Email as EmailNotificationService
  participant InApp as InAppNotificationService
  participant Push as PushNotificationService

  Kafka->>Consumer: domain event JSON
  Consumer->>Service: onXxx(event)
  Service->>Service: plan channels

  loop each plan (isolated try/catch)
    Service->>Repo: find existing by idempotency key
    alt new or FAILED/RETRYING
      Service->>Repo: save PENDING
      Service->>Delivery: deliver
      Delivery->>Delivery: check expiry
      Delivery->>Repo: PROCESSING
      Delivery->>Dispatcher: dispatch
      alt EMAIL
        Dispatcher->>Email: render + send via JavaMail
      else IN_APP
        Dispatcher->>InApp: render, persist inbox fields, SSE
      else PUSH
        Dispatcher->>Push: render or SKIPPED if no tokens
      end
      Delivery->>Repo: SENT / FAILED / SKIPPED / EXPIRED
    else SENT/PROCESSING/SKIPPED/EXPIRED
      Service-->>Service: skip
    end
  end
```

## Status lifecycle

```mermaid
stateDiagram-v2
  [*] --> PENDING
  PENDING --> PROCESSING
  PROCESSING --> SENT
  PROCESSING --> FAILED
  PROCESSING --> SKIPPED
  PENDING --> EXPIRED
  PROCESSING --> EXPIRED
  FAILED --> RETRYING
  RETRYING --> SENT
  RETRYING --> FAILED
  FAILED --> EXPIRED
```

| Status | Meaning |
|--------|---------|
| `PENDING` | Row created, delivery not started |
| `PROCESSING` | Channel handler invoked |
| `SENT` | Delivered successfully |
| `FAILED` | Delivery error; eligible for Kafka redelivery or scheduled retry |
| `RETRYING` | Scheduled retry in progress |
| `SKIPPED` | Push with no device tokens, or email retry skipped because IN_APP already read |
| `EXPIRED` | Past `expiresAt` before delivery or during scheduled retry |

## Idempotency and retry

**Duplicate key:** `(userId, channel, eventType, referenceId)`.

Status-aware behavior:

- **SENT / PROCESSING / SKIPPED / EXPIRED** → skip (no duplicate send)
- **FAILED / RETRYING** → reuse row and attempt delivery again (fixes the old bug where any existing row blocked retries)

**Resilience layers:**

1. **Per-plan isolation** — one channel failure does not block other plans in the same Kafka message
2. **Spring Retry** — `@Retryable` on `JavaMailEmailProvider` for transient SMTP errors (3 attempts, 500ms exponential backoff)
3. **Kafka error handler** — 3 retries + DLT topics (`{topic}.DLT`)
4. **Scheduled retry** — `FailedNotificationRetryJob` every 60s retries FAILED email rows (max 3 attempts)
5. **Cross-channel dedup (optional)** — scheduled email retry skipped if matching IN_APP notification was already read
6. **TTL / expiry** — EMAIL 24h; PUSH 15–60m by event type; IN_APP no expiry

## REST and SSE APIs

All routes are exposed via gateway at `/api/v1/notifications/**` → `notification-service:8084`.

| Method | Path | Purpose |
|--------|------|---------|
| `GET` | `/api/v1/notifications` | Paginated IN_APP inbox (`X-User-Id` header) |
| `GET` | `/api/v1/notifications/stream` | SSE stream for real-time IN_APP updates |
| `PATCH` | `/api/v1/notifications/{id}/read` | Mark notification read |
| `POST` | `/api/v1/notifications/device-tokens` | Register push device token |
| `DELETE` | `/api/v1/notifications/device-tokens/{token}` | Unregister token |

**SSE pattern:** connect → heartbeat → reconnect on disconnect → poll inbox since last seen as fallback. DB is source of truth; SSE is best-effort.

## Configuration (local)

| Resource | Value |
|----------|--------|
| Service port | 8084 |
| PostgreSQL | `localhost:5436` / `notification_db` |
| Kafka | `localhost:9092`, group `notification-service` |
| SMTP | `localhost:1025` (MailDev) |
| Mail UI | http://localhost:1080 |
| Gateway | http://localhost:8080 |

**Kafka JSON types:** `application.yml` maps all five event DTOs under `spring.json.type.mapping`. Each typed `@KafkaListener` method receives the correct DTO.

## Extension points

| Goal | What to add |
|------|-------------|
| New event | DTO + `NotificationService.onXxx` method + `NotificationTemplateKey` case in each channel renderer |
| New channel | `NotificationChannel` value + `NotificationChannelHandler` bean + channel content renderer |
| Real push | Replace `MockPushProvider` with Firebase/APNs adapter |
| Multi-pod SSE | Redis pub/sub fan-out (not implemented) |

## Testing

Run from `notification-service`:

```powershell
.\mvnw.cmd test
```

See [TESTING.md](./TESTING.md) for test layers.

## Related docs

- [EMAIL_SERVICE_FLOW.md](./EMAIL_SERVICE_FLOW.md) — email channel details (partially superseded by this overview)
- Notion refactor series — architecture before/after + LinkedIn article drafts
