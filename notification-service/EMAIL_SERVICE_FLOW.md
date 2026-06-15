# Notification Email Flow

For architecture, platform context, and fan-out vs routing, see [NOTIFICATION_SERVICE_OVERVIEW.md](./NOTIFICATION_SERVICE_OVERVIEW.md).

This document explains how the `notification-service` currently processes a `UserRegisteredEvent`, how the event is routed, how a notification is persisted, and how email delivery is delegated to JavaMailSender.

The code is intentionally split into two routing layers:

- `event/` decides what notification plans should be created from an incoming domain event.
- `core/` decides how each notification plan is persisted and dispatched to a channel handler.
- `email/` contains the email-specific template rendering and provider integration.

## Package Map

| Package | Responsibility |
|---|---|
| `consumer` | Kafka entry point that receives events |
| `event` | Event routing and plan creation |
| `core` | Notification persistence, channel dispatch, and lifecycle management |
| `email` | Email message rendering and delivery |
| `dto` | Incoming event payloads |

## Main Idea

The service separates three concerns:

1. What happened? -> handled by an event handler.
2. What should be sent? -> represented by a `NotificationPlan`.
3. How is it delivered? -> handled by a channel-specific handler and provider.

That means a single event can fan out into one or more notification plans. Each plan can target a different channel and use a different template.

## Current Flow

Today, `UserRegisteredEvent` is the only event wired end-to-end. The current flow is:

1. Kafka delivers a `UserRegisteredEvent` to `UserRegisteredEventConsumer`.
2. The consumer forwards the event to `NotificationService`.
3. `NotificationService` asks `NotificationEventRouter` to find the right `NotificationEventHandler`.
4. `UserRegisteredNotificationEventHandler` creates one or more `NotificationPlan` objects.
5. `NotificationService` loops through each plan.
6. For each plan, it:
   - checks for duplicates,
   - persists a `Notification`,
   - marks it as `PROCESSING`,
   - sends it through `NotificationDispatcher`,
   - marks it as `SENT` or `FAILED`.
7. `NotificationDispatcher` finds the right `NotificationChannelHandler` for the plan channel.
8. `EmailNotificationService` renders the email template and delegates actual sending to `EmailProvider`.
9. `JavaMailEmailProvider` uses `JavaMailSender` to deliver the message.

## Architectural Diagram

```mermaid
flowchart LR
  K[Kafka topic] --> C[UserRegisteredEventConsumer]
  C --> S[NotificationService]
  S --> ER[NotificationEventRouter]
  ER --> EH[UserRegisteredNotificationEventHandler]
  EH --> P[NotificationPlan list]
  S --> DB[(NotificationRepository)]
  S --> D[NotificationDispatcher]
  D --> CH[EmailNotificationService]
  CH --> T[EmailTemplateRenderer]
  T --> M[EmailMessage]
  CH --> EP[EmailProvider]
  EP --> JM[JavaMailEmailProvider]
  JM --> SMTP[(SMTP / MailDev)]
```

## Sequence Diagram

```mermaid
sequenceDiagram
  participant Kafka as Kafka
  participant Consumer as UserRegisteredEventConsumer
  participant Service as NotificationService
  participant Router as NotificationEventRouter
  participant EventHandler as UserRegisteredNotificationEventHandler
  participant Repo as NotificationRepository
  participant Dispatcher as NotificationDispatcher
  participant EmailService as EmailNotificationService
  participant Renderer as EmailTemplateRenderer
  participant Provider as EmailProvider
  participant JavaMail as JavaMailEmailProvider
  participant Smtp as SMTP/MailDev

  Kafka->>Consumer: UserRegisteredEvent
  Consumer->>Service: handle(event)
  Service->>Router: route(event)
  Router->>EventHandler: eventClass() match
  EventHandler-->>Router: List<NotificationPlan>
  Router-->>Service: List<NotificationPlan>

  loop for each NotificationPlan
    Service->>Repo: existsByUserIdAndChannelAndEventTypeAndReferenceId(...)
    alt not duplicate
      Service->>Repo: save(notification: PENDING)
      Service->>Repo: save(notification: PROCESSING)
      Service->>Dispatcher: dispatch(notification, plan)
      Dispatcher->>EmailService: send(notification, plan)
      EmailService->>Renderer: render(plan)
      Renderer-->>EmailService: EmailMessage
      EmailService->>Provider: send(EmailMessage)
      Provider->>JavaMail: send(message)
      JavaMail->>Smtp: deliver email
      Service->>Repo: save(notification: SENT)
    else duplicate
      Service-->>Service: skip
    end
  end
```

## Class Responsibilities

### `UserRegisteredEventConsumer`

File: `src/main/java/com/fanpay/notification/consumer/UserRegisteredEventConsumer.java`

This is the Kafka entry point. It should stay thin. Its job is to accept the event and forward it to the core service.

### `NotificationEventRouter`

File: `src/main/java/com/fanpay/notification/event/NotificationEventRouter.java`

This router decides which event handler can process the incoming event object.

- It receives `List<NotificationEventHandler<?>>` from Spring.
- Spring builds that list automatically from all beans implementing `NotificationEventHandler`.
- The router calls `eventClass()` on each handler to find a match.
- Once a handler matches, it asks that handler to create notification plans.

### `UserRegisteredNotificationEventHandler`

File: `src/main/java/com/fanpay/notification/event/UserRegisteredNotificationEventHandler.java`

This handler knows what to do with `UserRegisteredEvent`.

It currently creates one `NotificationPlan` for email, but it could create many plans later. For example:

- email welcome message
- SMS welcome message
- push notification

It also defines the template key and the template variables used by the email renderer.

### `NotificationPlan`

File: `src/main/java/com/fanpay/notification/event/NotificationPlan.java`

This is the bridge between an event and a concrete notification to send.

It carries:

- `userId`
- `channel`
- `eventType`
- `referenceId`
- `templateKey`
- `payload`
- `templateVariables`

### `NotificationService`

File: `src/main/java/com/fanpay/notification/core/NotificationService.java`

This is the core orchestration layer.

It:

- routes the incoming event into plans,
- persists each notification,
- checks for duplicates,
- moves the notification through lifecycle states,
- delegates actual delivery to the channel dispatcher.

### `NotificationDispatcher`

File: `src/main/java/com/fanpay/notification/core/NotificationDispatcher.java`

This dispatcher selects the right channel handler.

- It receives `List<NotificationChannelHandler>` from Spring.
- It stores them in an `EnumMap<NotificationChannel, NotificationChannelHandler>`.
- It looks up the handler using `notification.getChannel()`.

### `EmailNotificationService`

File: `src/main/java/com/fanpay/notification/email/EmailNotificationService.java`

This is the email channel handler.

It:

- declares that it handles `NotificationChannel.EMAIL`,
- asks `EmailNotificationContentRenderer` for a ready-to-send message,
- delegates sending to the email provider.

### `EmailNotificationContentRenderer`

File: `src/main/java/com/fanpay/notification/email/EmailNotificationContentRenderer.java`

Channel-specific contract for email copy. Converts `templateKey + payload` into `NotificationContent`.

### `DefaultEmailNotificationContentRenderer`

File: `src/main/java/com/fanpay/notification/email/DefaultEmailNotificationContentRenderer.java`

Maps `NotificationTemplateKey` values to full email bodies (multiline letters with transaction/transfer details).

### `EmailProvider`

File: `src/main/java/com/fanpay/notification/email/EmailProvider.java`

This is the provider contract for email delivery.

It keeps `JavaMailSender` hidden behind one abstraction so future providers can be added later without changing the channel handler.

### `JavaMailEmailProvider`

File: `src/main/java/com/fanpay/notification/email/JavaMailEmailProvider.java`

This is the current provider implementation.

It converts `EmailMessage` into `SimpleMailMessage` and sends it with `JavaMailSender`.

## Why This Structure Helps

This setup gives the service two separate extension points:

### Add a new event type

Create a new class that implements `NotificationEventHandler`.

Example:

- `TransferCompletedNotificationEventHandler`
- `PaymentFailedNotificationEventHandler`

### Add a new channel

Create a new class that implements `NotificationChannelHandler`.

Example:

- `SmsNotificationService`
- `PushNotificationService`

### Add multiple messages for one event

Return multiple `NotificationPlan` objects from the event handler.

Example:

- email plan
- SMS plan
- push plan

Each plan can carry its own template key and variables, so the same event can produce different formatted messages depending on the channel.

## Notes On Idempotency

The duplicate check in `NotificationService` uses:

- `userId`
- `channel`
- `eventType`
- `referenceId`

This is useful for preventing repeated sends when a message is replayed or retried.

If you later introduce a true event identifier in the upstream event payload, you can carry that through `NotificationPlan` and use it as a stronger correlation key.

## Extension Example

If a future event needs both email and SMS:

1. `TransferCompletedNotificationEventHandler` returns two plans.
2. One plan has `channel = EMAIL`.
3. The other plan has `channel = SMS`.
4. `NotificationService` persists and processes both independently.
5. `NotificationDispatcher` routes each plan to the correct channel handler.

That allows one business event to fan out into different messages without making the core service brittle.

