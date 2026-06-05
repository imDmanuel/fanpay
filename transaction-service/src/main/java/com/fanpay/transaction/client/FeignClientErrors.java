package com.fanpay.transaction.client;

import feign.FeignException;

final class FeignClientErrors {

  private FeignClientErrors() {
  }

  static void rethrowClientErrors(Throwable cause) {
    FeignException clientError = findFeignClientError(cause);
    if (clientError != null) {
      throw clientError;
    }
  }

  private static FeignException findFeignClientError(Throwable cause) {
    for (Throwable current = cause; current != null; current = current.getCause()) {
      if (current instanceof FeignException feignException) {
        int status = feignException.status();
        if (status >= 400 && status < 500) {
          return feignException;
        }
      }
    }
    return null;
  }
}
