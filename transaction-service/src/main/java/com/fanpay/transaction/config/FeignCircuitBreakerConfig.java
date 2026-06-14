package com.fanpay.transaction.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.CircuitBreakerNameResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One circuit breaker per Feign client (wallet-service, identity-service) so YAML instance
 * config and open/half-open state apply to all methods on that client.
 *
 * <p>Next: bulkhead via {@code FeignResilienceCapability} — see {@code FEIGN_BULKHEAD_PLAN.md}.
 * Retry is deferred — see {@code FEIGN_RETRY_GUIDE.md} (TODO).
 */
@Configuration
@Slf4j
public class FeignCircuitBreakerConfig {

  @Bean
  public CircuitBreakerNameResolver circuitBreakerNameResolver() {
    return (feignClientName, target, method) -> feignClientName;
  }

  @Bean
  public RegistryEventConsumer<CircuitBreaker> circuitBreakerEventConsumer() {
    return new RegistryEventConsumer<>() {
      @Override
      public void onEntryAddedEvent(EntryAddedEvent<CircuitBreaker> entryAddedEvent) {
        registerStateListener(entryAddedEvent.getAddedEntry());
      }

      @Override
      public void onEntryRemovedEvent(EntryRemovedEvent<CircuitBreaker> entryRemoveEvent) {
        // no-op
      }

      @Override
      public void onEntryReplacedEvent(EntryReplacedEvent<CircuitBreaker> entryReplacedEvent) {
        registerStateListener(entryReplacedEvent.getNewEntry());
      }

      private void registerStateListener(CircuitBreaker circuitBreaker) {
        circuitBreaker.getEventPublisher()
            .onStateTransition(event -> log.info(
                "Circuit breaker '{}' state: {} -> {}",
                circuitBreaker.getName(),
                event.getStateTransition().getFromState(),
                event.getStateTransition().getToState()));
      }
    };
  }
}
