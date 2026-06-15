# Testing Guide

This service now has its first test layer in place.

## What we test first

- `event/` tests verify event-to-plan mapping.
- `email/`, `inapp/`, `push/` tests verify per-channel template rendering and channel delegation.
- `core/` tests verify notification lifecycle and dispatching.
- `NotificationServiceApplicationTests` keeps a lightweight Spring smoke test.

## How to think about tests

1. Start with pure unit tests for logic that has no side effects.
2. Add Mockito when a class depends on repositories, dispatchers, or external providers.
3. Keep Spring context tests rare and lightweight.

## Run them

From `notification-service`:

```bash
./mvnw test
```

On Windows:

```powershell
.\mvnw.cmd test
```

## Good next step

Once you’re comfortable with these, we can add a second layer:

- repository tests with a real test database
- controller tests for HTTP endpoints
- Kafka listener tests for message handling
