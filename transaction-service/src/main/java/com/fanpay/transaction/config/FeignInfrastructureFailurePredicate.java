package com.fanpay.transaction.config;

import feign.FeignException;

import java.util.function.Predicate;

/**
 * Records infrastructure failures (5xx, timeouts, connection errors) for the circuit breaker.
 * Ignores downstream 4xx responses so business errors (e.g. insufficient funds) do not open the circuit.
 */
public class FeignInfrastructureFailurePredicate implements Predicate<Throwable> {

  @Override
  public boolean test(Throwable throwable) {
    return !isClientError(throwable);
  }

  private static boolean isClientError(Throwable throwable) {
    for (Throwable current = throwable; current != null; current = current.getCause()) {
      if (current instanceof FeignException feignException) {
        int status = feignException.status();
        return status >= 400 && status < 500;
      }
    }
    return false;
  }
}
