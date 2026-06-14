# Feign bulkhead implementation plan (transaction-service)

**Status: implemented** — see `FeignResilienceCapability`, `FeignResilienceConfig`, and bulkhead tests in `FeignClientResilienceIntegrationTest`.

## Goal

Limit **concurrent in-flight Feign calls** per downstream client (`wallet-service`, `identity-service`) so a slow or overloaded wallet cannot tie up unbounded threads in transaction-service.

Bulkhead applies **per HTTP call** inside Feign — not on `deposit()` / `initiateTransfer()` as a whole.

## What we have today

```
CircuitBreaker → HTTP → FallbackFactory
```

Spring Cloud wires CB via `spring.cloud.openfeign.circuitbreaker.enabled=true` and `FeignCircuitBreakerInvocationHandler`. YAML under `resilience4j.circuitbreaker.instances.*` is bound automatically.

Bulkhead YAML alone would **not** run — same lesson as retry. It must be wired on the Feign invocation path.

## Target stack (bulkhead only)

```
Bulkhead → CircuitBreaker → HTTP → FallbackFactory
```

Later, when retry is implemented (TODO):

```
Bulkhead → Retry → CircuitBreaker → HTTP → FallbackFactory
```

Bulkhead stays **outside** retry so each retry attempt competes for a concurrency slot.

## What we will not do

| Approach | Why skip |
|----------|----------|
| `@Bulkhead` on `DepositService` / `TransferService` | Limits whole orchestration (DB + multiple Feign calls), not wallet HTTP |
| `resilience4j-feign` full migration | CB + fallbacks already work on Spring Cloud; incremental capability is enough |
| Thread-pool bulkhead | Requires `CompletableFuture` per call; keep semaphore bulkhead for sync Feign |
| Service-layer + Feign double bulkhead | One boundary only: Feign client |

## Implementation steps

### 1. `FeignResilienceCapability` (new)

Location: `config/FeignResilienceCapability.java`

- Implement Feign `Capability`.
- Inject `BulkheadRegistry`.
- In `enrich(InvocationHandlerFactory delegate)`:
  - Create inner handler from delegate (this is Spring's CB + fallback handler).
  - Resolve instance name from `target.name()` → `wallet-service` / `identity-service` (same as `CircuitBreakerNameResolver`).
  - Wrap with `Bulkhead.decorateCallable(bulkhead, () -> inner.invoke(...))`.
- Register as `@Bean` with `@Order(Ordered.LOWEST_PRECEDENCE)` so bulkhead wraps **outside** the circuit breaker handler.

Design for extension: same class will add `Retry.decorateCallable` later without a second integration model.

### 2. Config bean

Location: extend `FeignCircuitBreakerConfig` or new `FeignResilienceConfig.java`

- `@Bean Capability feignResilienceCapability(BulkheadRegistry bulkheadRegistry)`.
- Optional: `RegistryEventConsumer<Bulkhead>` for call-rejected / finished events (mirror CB state logging).

### 3. `application.yaml`

```yaml
resilience4j:
  bulkhead:
    instances:
      wallet-service:
        max-concurrent-calls: 25
        max-wait-duration: 0    # fail fast when full; tune or add short wait later
      identity-service:
        max-concurrent-calls: 10
        max-wait-duration: 0
```

Start conservative; tune from load tests. `max-wait-duration: 0` → immediate `BulkheadFullException` when saturated.

### 4. Fallback behavior

`BulkheadFullException` should reach `WalletClientFallbackFactory` / `IdentityClientFallbackFactory` and return **503** (`ServiceUnavailableException`), same UX as wallet down.

Verify fallbacks do not mis-handle bulkhead rejections as 500. Add explicit handling in fallback if tests show otherwise.

### 5. No `@FeignClient` changes

`WalletClient` and `IdentityClient` stay as-is (`fallbackFactory` only).

### 6. Tests — `FeignClientResilienceIntegrationTest`

| Test | Setup | Expect |
|------|-------|--------|
| Under limit | Normal happy-path deposit | 200 |
| Saturated bulkhead | WireMock delay + N parallel deposits exceeding `max-concurrent-calls` | Extra requests 503 |
| CB still works | Existing tests unchanged | Pass |
| 422 business error | Existing test unchanged | CB stays CLOSED |

Test profile (`application-test.yaml`): use **low** `max-concurrent-calls` (e.g. 2) so saturation is easy to trigger without many threads.

### 7. Docs

- Update `CIRCUIT_BREAKER.md` → rename or add section linking bulkhead + resilience roadmap.
- Mark retry as TODO in `FEIGN_RETRY_GUIDE.md` (done).

## Dependencies

- `spring-cloud-starter-circuitbreaker-resilience4j` — Feign circuit breaker (existing)
- `resilience4j-spring-boot3` — `BulkheadRegistry` + YAML binding for bulkhead instances

## Verification

```powershell
cd transaction-service
.\mvnw.cmd test
```

Requires Docker (Testcontainers). All existing CB tests must still pass.

## Open decisions (resolve during implementation)

1. **`max-concurrent-calls`** for wallet vs identity in production YAML (25 / 10 are starting guesses).
2. **`max-wait-duration`**: 0 (fail fast) vs short queue (e.g. 50ms).
3. Whether bulkhead rejections need a dedicated message vs generic "service unavailable".

## Related files

- `config/FeignCircuitBreakerConfig.java` — CB naming + event logging (pattern to mirror)
- `config/FeignInfrastructureFailurePredicate.java` — unrelated to bulkhead; keep as-is
- `client/FeignClientResilienceIntegrationTest.java` — extend for bulkhead
- `FEIGN_RETRY_GUIDE.md` — TODO; Option C slots into `FeignResilienceCapability` later
