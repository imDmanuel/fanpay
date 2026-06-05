package com.fanpay.transaction.common.exceptions;

import org.springframework.http.HttpStatus;

public class ServiceUnavailableException extends BusinessException{

  public ServiceUnavailableException(String message) {
    super(message, HttpStatus.SERVICE_UNAVAILABLE);
  }

  public ServiceUnavailableException(String message, Throwable cause) {
    super(message, HttpStatus.SERVICE_UNAVAILABLE, cause);
  }

}
