# Circuit breaker recommendations (transaction-service)

Reference for Fanpay `transaction-service` Feign + Resilience4j setup.

## What we implemented (done)

- **Feign circuit breaker** via `spring-cloud-starter-circuitbreaker-resilience4j`
- **Enable integration** in `application.yaml`:
  - `spring.cloud.openfeign.circuitbreaker.enabled: true`
  - `spring.cloud.openfeign.circuitbreaker.group.enabled: true`
- **Fallback factories**: `WalletClientFallbackFactory`, `IdentityClientFallbackFactory` — 503 when infrastructure fails or circuit is open; **rethrows 4xx** so business errors reach `TransferService` / `DepositService`
- **Service URLs** via `fanpay.services.wallet-url` and `fanpay.services.identity-url`
- **Per-client Feign timeouts** under `feign.client.config.wallet-service` / `identity-service`
- **Resilience4j config** keyed to `@FeignClient` names:
  - `resilience4j.circuitbreaker.instances.wallet-service`
  - `resilience4j.circuitbreaker.instances.identity-service`
  - `minimum-number-of-calls: 5`
  - `record-failure-predicate: FeignInfrastructureFailurePredicate` (4xx business errors do not trip the breaker)
- **`FeignCircuitBreakerConfig`**: shared breaker id per client + state transition logs at INFO
- **`FeignResilienceCapability` + `FeignResilienceConfig`**: semaphore bulkhead + GET-only retry per Feign client
- **`resilience4j.bulkhead.instances`**: `wallet-service` (25), `identity-service` (10); test profile uses 2 for saturation tests
- **`resilience4j.retry.instances`**: `wallet-service`, `identity-service` — GET-only retry (wallet POST not retried); see `FEIGN_RETRY_GUIDE.md`
- **`Retryer.NEVER_RETRY`** Feign bean — disables Feign built-in retry
- **Integration tests**: `FeignClientResilienceIntegrationTest` (Testcontainers + WireMock)
- **No** `@CircuitBreaker` on `TransferService` / `DepositService`

Config and fallbacks live in **transaction-service** (the caller), not in wallet-service or identity-service.

## Group mode + shared breaker id

`group.enabled: true` shares executor and config fallback per Feign client name.

`CircuitBreakerNameResolver` returns `feignClientName`, so breaker **state** is shared per client (`wallet-service`, `identity-service`).

## Verified

Manual deposit test (wallet down, fresh idempotency keys) and automated tests cover:

| Scenario | Test |
|----------|------|
| Fallback + circuit opens | `depositOpensWalletCircuitWhenServiceUnavailable` |
| Transfer with wallet down | `transferReturns503WhenWalletUnavailable` |
| HALF_OPEN → CLOSED recovery | `walletCircuitRecoversAfterHalfOpenProbe` |
| 422 insufficient funds does not open circuit | `walletBusinessClientErrorsDoNotOpenCircuit` |
| Identity circuit | `identityCircuitOpensWhenServiceUnavailable` |
| Bulkhead happy path | `walletBulkheadDoesNotBreakHappyPath` |
| Bulkhead saturation → 503 | `walletBulkheadRejectsWhenSaturated` |
| GET retry then succeed | `walletGetRetriesThenSucceeds` — **failing** |
| POST no retry | `walletPostDoesNotRetry` — **failing** |
| Identity GET retry | `identityGetRetriesThenSucceeds` — **failing** |
| CB failure count with retry | `retryRecordsMultipleFailuresPerLogicalCallOnCircuitBreaker` |

Run tests (requires Docker for Testcontainers):

```powershell
cd transaction-service
.\mvnw.cmd test
```

**Manual testing:** use a **new `idempotencyKey`** per request so duplicate-deposit short-circuit does not skip Feign calls.

## Resilience roadmap

| Pattern | Status | Doc |
|---------|--------|-----|
| Circuit breaker | **Done** | This file |
| Bulkhead | **Done** | `FEIGN_BULKHEAD_PLAN.md`, `FeignResilienceCapability` |
| Retry | **Wired, tests failing** | `FEIGN_RETRY_GUIDE.md` — fallback/retry ordering issue |
| Rate limiter / time limiter | Not planned | — |

## Call flow (Feign)

```
Bulkhead → Retry (GET only) → CircuitBreaker → HTTP → FallbackFactory (on failure)
```

Bulkhead rejections surface as 503 via `FeignResilienceCapability` (`BulkheadFullException` → `ServiceUnavailableException`). Circuit-open and exhausted-retry failures surface as 503 via fallback factories.

**Retry caveat:** fallback runs inside the circuit breaker handler on each attempt, so retry may not see the original `RetryableException` — see `FEIGN_RETRY_GUIDE.md`.

## Optional tuning (later)

| Item | Purpose |
|------|---------|
| Actuator `/actuator/circuitbreakers` | Visibility without logs |
| Split YAML via `spring.config.import` | Organization only |

## Application / service-level `@CircuitBreaker` — skip

Avoid on `initiateTransfer` / `deposit` — wraps DB, outbox, and multiple Feign calls in one breaker.

## Troubleshooting

**503 + `Wallet service is currently unavailable`** — fallback works on any failed call, not only when OPEN.

| Symptom | Likely cause |
|---------|----------------|
| Breaker never opens | Same `idempotencyKey` reused |
| Breaker never opens | DevTools restart resets in-memory state |
| OPEN but same 503 message | Expected; look for `NOT_PERMITTED` or state transition logs |

**Temporary debug logging:**

```yaml
logging:
  level:
    io.github.resilience4j.circuitbreaker: DEBUG
    org.springframework.cloud.openfeign: DEBUG
```

## Related files

- `src/main/resources/application.yaml`
- `config/FeignCircuitBreakerConfig.java`
- `config/FeignResilienceCapability.java`, `config/FeignResilienceConfig.java`
- `config/FeignInfrastructureFailurePredicate.java`
- `src/test/java/.../FeignClientResilienceIntegrationTest.java`
- `client/WalletClient.java`, `client/IdentityClient.java`
- `client/WalletClientFallbackFactory.java`, `client/IdentityClientFallbackFactory.java`
- `client/FeignClientErrors.java`
