package com.fanpay.transaction.config;

import feign.Capability;
import feign.InvocationHandlerFactory;
import feign.Target;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import org.springframework.cloud.openfeign.CircuitBreakerNameResolver;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.function.Supplier;

/**
 * Wraps each Feign client invocation with Resilience4j bulkhead (and retry later).
 * Sits outside Spring Cloud's circuit breaker handler: Bulkhead → CircuitBreaker → HTTP.
 */
public class FeignResilienceCapability implements Capability {

  private final BulkheadRegistry bulkheadRegistry;
  private final CircuitBreakerNameResolver circuitBreakerNameResolver;

  public FeignResilienceCapability(
      BulkheadRegistry bulkheadRegistry,
      CircuitBreakerNameResolver circuitBreakerNameResolver) {
    this.bulkheadRegistry = bulkheadRegistry;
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
        return executeWithResilience(bulkhead, delegateHandler, proxy, method, args);
      };
    };
  }

  private String resolveInstanceName(Target<?> target, Method method) {
    return circuitBreakerNameResolver.resolveCircuitBreakerName(target.name(), target, method);
  }

  private static Object executeWithResilience(
      Bulkhead bulkhead,
      InvocationHandler delegateHandler,
      Object proxy,
      Method method,
      Object[] args) throws Throwable {
    Supplier<Object> downstream = () -> invokeDelegate(delegateHandler, proxy, method, args);
    // TODO(retry): wrap downstream with Retry.decorateSupplier(retry, downstream) before bulkhead.
    Supplier<Object> bulkheadCall = Bulkhead.decorateSupplier(bulkhead, downstream);
    return bulkheadCall.get();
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
