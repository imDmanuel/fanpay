package com.fanpay.transaction.config;

import com.fanpay.transaction.common.exceptions.ServiceUnavailableException;
import feign.Capability;
import feign.InvocationHandlerFactory;
import feign.Target;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.cloud.openfeign.CircuitBreakerNameResolver;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.function.Supplier;

/**
 * Wraps each Feign client invocation with Resilience4j bulkhead and retry (GET only).
 * Sits outside Spring Cloud's circuit breaker handler:
 * Bulkhead → Retry (GET only) → CircuitBreaker → HTTP.
 */
public class FeignResilienceCapability implements Capability {

  private final BulkheadRegistry bulkheadRegistry;
  private final RetryRegistry retryRegistry;
  private final CircuitBreakerNameResolver circuitBreakerNameResolver;

  public FeignResilienceCapability(
      BulkheadRegistry bulkheadRegistry,
      RetryRegistry retryRegistry,
      CircuitBreakerNameResolver circuitBreakerNameResolver) {
    this.bulkheadRegistry = bulkheadRegistry;
    this.retryRegistry = retryRegistry;
    this.circuitBreakerNameResolver = circuitBreakerNameResolver;
  }

  @Override
  public InvocationHandlerFactory enrich(InvocationHandlerFactory invocationHandlerFactory) {
    return (target, dispatch) -> {
      InvocationHandler delegateHandler = invocationHandlerFactory.create(target, dispatch);
      return (proxy, method, args) -> {
        if (isObjectMethod(method)) {
          return delegateHandler.invoke(proxy, method, args);
        }
        Bulkhead bulkhead = bulkheadRegistry.bulkhead(resolveInstanceName(target, method));
        return executeWithResilience(bulkhead, target, delegateHandler, proxy, method, args);
      };
    };
  }

  private String resolveInstanceName(Target<?> target, Method method) {
    return circuitBreakerNameResolver.resolveCircuitBreakerName(target.name(), target, method);
  }

  private Object executeWithResilience(
      Bulkhead bulkhead,
      Target<?> target,
      InvocationHandler delegateHandler,
      Object proxy,
      Method method,
      Object[] args) throws Throwable {
    Supplier<Object> downstream = () -> invokeDelegate(delegateHandler, proxy, method, args);
    if (isRetryable(method)) {
      Retry retry = retryRegistry.retry(resolveInstanceName(target, method));
      downstream = Retry.decorateSupplier(retry, downstream);
    }
    Supplier<Object> bulkheadCall = Bulkhead.decorateSupplier(bulkhead, downstream);
    try {
      return bulkheadCall.get();
    } catch (BulkheadFullException e) {
      throw new ServiceUnavailableException(bulkhead.getName() + " is currently at capacity", e);
    }
  }

  private static boolean isRetryable(Method method) {
    return method.isAnnotationPresent(GetMapping.class);
  }

  private static Object invokeDelegate(
      InvocationHandler delegateHandler,
      Object proxy,
      Method method,
      Object[] args) {
    try {
      return delegateHandler.invoke(proxy, method, args);
    } catch (Throwable throwable) {
      sneakyThrow(throwable);
      throw new AssertionError("unreachable");
    }
  }

  @SuppressWarnings("unchecked")
  private static <T extends Throwable> void sneakyThrow(Throwable throwable) throws T {
    throw (T) throwable;
  }

  private static boolean isObjectMethod(Method method) {
    return method.getDeclaringClass() == Object.class;
  }
}
