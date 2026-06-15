# Feign + Resilience4j retry guide (transaction-service)

> **Status: wired, tests failing** — Retry is integrated in `FeignResilienceCapability` (GET-only on wallet, all identity calls). See **Known issue: retry vs fallback** below before treating this as done.

## What is implemented

- **`FeignResilienceCapability`** — `RetryRegistry` injected; `@GetMapping` methods get `Retry.decorateSupplier` inside bulkhead
- **`FeignResilienceConfig`** — `Retryer.NEVER_RETRY` bean; retry attempt logging at INFO
- **YAML** — `resilience4j.retry.instances.wallet-service` and `identity-service` in `application.yaml` (500ms backoff) and `application-test.yaml` (50ms)
- **Scope** — wallet `GET` (`getAccountByUserIdAndCurrency`) and identity `GET` (`getUser`) only; wallet `POST` (`credit`/`debit`) **not** retried (double-ledger risk)
- **Integration tests added** — 4 new tests in `FeignClientResilienceIntegrationTest`; **3 currently fail** (see below)

**Decorator order (actual):**

```
Bulkhead → Retry (GET only) → CircuitBreaker + FallbackFactory → HTTP
```

Bulkhead is outermost: one concurrency slot covers the full retry sequence including backoff.

## Known issue: retry vs fallback (blocks green tests)

Spring Cloud OpenFeign runs **circuit breaker + fallback inside** the delegate that retry wraps:

```
Retry → [ CircuitBreaker → HTTP → FallbackFactory on failure ]
```

On a transient failure (e.g. connection reset):

1. HTTP throws `feign.RetryableException`
2. Circuit breaker handler invokes `WalletClientFallbackFactory` / `IdentityClientFallbackFactory` **immediately**
3. Fallback throws `ServiceUnavailableException` (503) with `RetryableException` as cause
4. Resilience4j retry sees the **outer** exception (`ServiceUnavailableException`)

Retry only runs when the thrown type matches `retry-exceptions` (`feign.RetryableException`, `java.io.IOException`). **`ServiceUnavailableException` is not in that list**, so retry stops after the first attempt even though the root cause is retryable.

**Attempted fix (insufficient):** removing `ServiceUnavailableException` from `ignore-exceptions` in YAML. That prevents “do not retry” from blocking it, but retry still does not run because SUE is not in `retry-exceptions`.

**Likely fixes (pick one):**

| Option | Approach | Trade-off |
|--------|----------|-----------|
| **A** | Add `ServiceUnavailableException` to `retry-exceptions`; keep `CallNotPermittedException` in `ignore-exceptions` (Resilience4j walks the cause chain) | Simplest YAML change; verify circuit-open does not retry |
| **B** | In `FeignResilienceCapability`, unwrap `ServiceUnavailableException` and rethrow cause when cause is `RetryableException` / `IOException` before retry sees it | Code-level; explicit control |
| **C** | Restructure so fallback runs only after retries exhaust (custom invocation handler, not Spring CB fallback path) | Matches original design intent; larger change |

**Separate test bug:** `walletPostDoesNotRetry` uses static `WireMock.verify(...)` which targets `localhost:8080` instead of the dynamic `wireMock` server instance. Use `wireMock.verify(...)` on the `WireMockServer` field.

## Retry safety prerequisites

Before enabling Feign-level retry on **write** calls (`creditAccount`, `debitAccount`):

1. **Wallet idempotency** — `CreditDebitRequest` is amount-only; wallet credit/debit has no idempotency key. Retrying POST after an ambiguous timeout can **double-ledger**.
2. **API idempotency ≠ Feign retry** — transaction-service `idempotencyKey` protects **client replays** of `deposit()` / `initiateTransfer()`, not internal retries of a single in-flight `creditAccount`.
3. **Deposit flow** — saves PENDING before credit; a timeout after wallet succeeded but before response returns is unsafe to blind-retry.
4. **Transfer flow** — debit/credit/rollback chain makes write retries especially risky.

**Safe rollout options when implementing retry:**

- Retry **GET only** (`getAccountByUserIdAndCurrency`) until wallet supports idempotency keys on credit/debit, **or**
- Add wallet-side idempotency first, then enable retry on writes with keys derived from `transactionId`.

**Decorator order** (extend existing capability):

```
Bulkhead → Retry → CircuitBreaker → HTTP → FallbackFactory
```

**Do not retry:** `BulkheadFullException`, `CallNotPermittedException` (via `ignore-exceptions` cause-chain check), 4xx `FeignException`. Feign built-in retry disabled via `Retryer.NEVER_RETRY` bean.

**Note:** Do **not** list `ServiceUnavailableException` in `ignore-exceptions` if fallback wraps retryable failures — unless you also add it to `retry-exceptions` or unwrap the cause in code (see **Known issue** above).

**Circuit breaker:** each retry attempt passes through the circuit breaker independently (verified: multiple CB failures per logical call). Documented trade-off; reordering would need deeper Spring Cloud changes.

## Why YAML alone did not work

```yaml
resilience4j:
  retry:
    instances:
      wallet-service:
        max-attempts: 3
        enable-exponential-backoff: true
```

That block only registers retry **configuration** in the Resilience4j registry. Nothing in the call path was bound to it:

- No `@Retry(name = "wallet-service")` on beans
- No Feign decorator that wraps calls with `Retry.decorateCallable(...)`
- Spring Cloud OpenFeign circuit breaker integration does **not** auto-apply `resilience4j.retry` from YAML

So retries never ran. Circuit breaker did run because `spring.cloud.openfeign.circuitbreaker.enabled=true` wires Feign explicitly.

## Recommended order of wrappers

For outbound Feign calls, the usual stack is:

```
Request → Retry → CircuitBreaker → Feign HTTP call → (error?) → FallbackFactory
```

Meaning:

1. **Retry** first — retry transient failures (connection reset, timeout) a few times
2. **Circuit breaker** — stop calling a dead service after enough failures
3. **Fallback** — return 503 when CB is open or retries are exhausted

Spring Cloud OpenFeign today gives you **CircuitBreaker + Fallback** out of the box. **Retry is extra** and must be added deliberately.

## Option A — Resilience4j `@Retry` on service methods (simple, not per-Feign-method)

Annotate methods that call Feign clients:

```java
@Retry(name = "wallet-service")
public TransactionResponse deposit(UUID userId, DepositRequest request) { ... }
```

YAML:

```yaml
resilience4j:
  retry:
    instances:
      wallet-service:
        max-attempts: 3
        wait-duration: 500ms
        enable-exponential-backoff: true
        exponential-backoff-multiplier: 2
        retry-exceptions:
          - feign.RetryableException
          - java.io.IOException
        ignore-exceptions:
          - com.fanpay.transaction.common.exceptions.ServiceUnavailableException
          - feign.FeignException$UnprocessableEntity
```

**Pros:** Minimal code, YAML-driven backoff.  
**Cons:** Retries the **whole** `deposit()` / `initiateTransfer()` including DB writes — dangerous unless the method is idempotent end-to-end (you have idempotency keys, but partial failures still need care).

## Option B — Feign-level retry via `Retryer` bean (Feign native, not Resilience4j YAML)

```java
@Configuration
public class FeignRetryConfig {

  @Bean
  public Retryer feignRetryer() {
    return new Retryer.Default(100, 500, 3); // period, maxPeriod, maxAttempts
  }
}
```

**Pros:** Retries only the HTTP call inside Feign.  
**Cons:** Does not use `resilience4j.retry` YAML; fixed backoff API; interacts with circuit breaker order — verify behavior in tests.

## Option C — Resilience4j retry on Feign (best fit for your setup)

Use a **custom Feign `Capability`** or decorate the circuit breaker supplier so each Feign invocation runs inside `Retry.decorateCallable(retry, supplier)`.

High-level steps:

1. Keep `spring-cloud-starter-circuitbreaker-resilience4j` (already present).
2. Add retry YAML under `resilience4j.retry.instances.wallet-service` (same names as circuit breaker).
3. Create a `FeignRetryCapability` (or extend existing `FeignCircuitBreakerConfig`) that:
   - Resolves retry instance name = `feignClientName` (same as your `CircuitBreakerNameResolver`)
   - Wraps the Feign method handler with Resilience4j `Retry`
4. Register the capability via `@Bean` or `@FeignClient(configuration = ...)`.

Pseudo-flow:

```java
Retry retry = retryRegistry.retry("wallet-service");
Callable<Object> retried = Retry.decorateCallable(retry, () -> actualFeignCall());
```

5. Ensure retry **does not** retry:
   - `ServiceUnavailableException` (circuit open / fallback)
   - 4xx `FeignException` (business errors) — align with `FeignInfrastructureFailurePredicate`
6. Add integration test: WireMock fails twice with connection reset, succeeds on 3rd attempt.

## Suggested retry YAML (when wired)

```yaml
resilience4j:
  retry:
    instances:
      wallet-service:
        max-attempts: 3
        wait-duration: 500ms
        enable-exponential-backoff: true
        exponential-backoff-multiplier: 2
        retry-exceptions:
          - feign.RetryableException
          - java.io.IOException
        ignore-exceptions:
          - com.fanpay.transaction.common.exceptions.ServiceUnavailableException
      identity-service:
        max-attempts: 3
        wait-duration: 500ms
        enable-exponential-backoff: true
        exponential-backoff-multiplier: 2
        retry-exceptions:
          - feign.RetryableException
          - java.io.IOException
        ignore-exceptions:
          - com.fanpay.transaction.common.exceptions.ServiceUnavailableException
```

With `max-attempts: 3` and multiplier `2`, waits are roughly: 500ms → 1000ms between attempts (plus call time).

## Interaction with circuit breaker

| Event | Should retry? | Should count as CB failure? |
|-------|---------------|----------------------------|
| Connection refused | Yes | Yes |
| Read timeout | Yes | Yes |
| 503 from wallet | Maybe once | Yes |
| 422 insufficient funds | No | No (`FeignInfrastructureFailurePredicate`) |
| Circuit OPEN (`CallNotPermittedException`) | No | N/A — fallback runs |

After retries are exhausted, the failure is recorded once on the circuit breaker (not once per retry attempt — verify with Resilience4j version/docs).

## Testing checklist

| # | Scenario | Test | Status |
|---|----------|------|--------|
| 1 | GET fails 2×, succeeds on 3rd | `walletGetRetriesThenSucceeds` | **FAIL** — 503, retry not recovering |
| 2 | Identity GET fails 2×, succeeds on 3rd | `identityGetRetriesThenSucceeds` | **FAIL** — fallback SUE on first attempt |
| 3 | POST credit fails once, no retry | `walletPostDoesNotRetry` | **FAIL** — wrong `WireMock.verify` target (use `wireMock.verify`) |
| 4 | Always fail → 503, CB opens | `retryRecordsMultipleFailuresPerLogicalCallOnCircuitBreaker` | Pass |
| 5 | 422 debit → no retry storm | `walletBusinessClientErrorsDoNotOpenCircuit` | Pass |
| 6 | Circuit OPEN → immediate fallback | `depositOpensWalletCircuitWhenServiceUnavailable` | Pass |

Run:

```powershell
cd transaction-service
.\mvnw.cmd test -Dtest=FeignClientResilienceIntegrationTest
```

## Dependencies

Already on classpath via `spring-cloud-starter-circuitbreaker-resilience4j`:

- Resilience4j Retry
- Spring Cloud CircuitBreaker factory

No extra dependency for Option A/C. Option B uses Feign core only.

## Related docs

- `CIRCUIT_BREAKER.md` — full resilience stack + roadmap
- `FEIGN_BULKHEAD_PLAN.md` — bulkhead (done)
- `FeignClientResilienceIntegrationTest` — WireMock + Testcontainers patterns
