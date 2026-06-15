package com.fanpay.transaction.config;

import feign.Capability;
import feign.Retryer;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.core.registry.EntryAddedEvent;
import io.github.resilience4j.core.registry.EntryRemovedEvent;
import io.github.resilience4j.core.registry.EntryReplacedEvent;
import io.github.resilience4j.core.registry.RegistryEventConsumer;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.CircuitBreakerNameResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

@Configuration
@Slf4j
public class FeignResilienceConfig {

  @Bean
  @Order(Ordered.LOWEST_PRECEDENCE)
  public Capability feignResilienceCapability(
      BulkheadRegistry bulkheadRegistry,
      RetryRegistry retryRegistry,
      CircuitBreakerNameResolver circuitBreakerNameResolver) {
    return new FeignResilienceCapability(bulkheadRegistry, retryRegistry, circuitBreakerNameResolver);
  }

  @Bean
  public Retryer feignRetryer() {
    return Retryer.NEVER_RETRY;
  }

  @Bean
  public RegistryEventConsumer<Bulkhead> bulkheadEventConsumer() {
    return new RegistryEventConsumer<>() {
      @Override
      public void onEntryAddedEvent(EntryAddedEvent<Bulkhead> entryAddedEvent) {
        registerCallRejectedListener(entryAddedEvent.getAddedEntry());
      }

      @Override
      public void onEntryRemovedEvent(EntryRemovedEvent<Bulkhead> entryRemoveEvent) {
        // no-op
      }

      @Override
      public void onEntryReplacedEvent(EntryReplacedEvent<Bulkhead> entryReplacedEvent) {
        registerCallRejectedListener(entryReplacedEvent.getNewEntry());
      }

      private void registerCallRejectedListener(Bulkhead bulkhead) {
        bulkhead.getEventPublisher()
            .onCallRejected(event -> log.info(
                "Bulkhead '{}' rejected call (max concurrent calls reached)",
                bulkhead.getName()));
      }
    };
  }

  @Bean
  public RegistryEventConsumer<Retry> retryEventConsumer() {
    return new RegistryEventConsumer<>() {
      @Override
      public void onEntryAddedEvent(EntryAddedEvent<Retry> entryAddedEvent) {
        registerRetryListener(entryAddedEvent.getAddedEntry());
      }

      @Override
      public void onEntryRemovedEvent(EntryRemovedEvent<Retry> entryRemoveEvent) {
        // no-op
      }

      @Override
      public void onEntryReplacedEvent(EntryReplacedEvent<Retry> entryReplacedEvent) {
        registerRetryListener(entryReplacedEvent.getNewEntry());
      }

      private void registerRetryListener(Retry retry) {
        retry.getEventPublisher()
            .onRetry(event -> log.info(
                "Retry '{}' attempt {} for {}",
                retry.getName(),
                event.getNumberOfRetryAttempts(),
                event.getLastThrowable().toString()));
      }
    };
  }
}
