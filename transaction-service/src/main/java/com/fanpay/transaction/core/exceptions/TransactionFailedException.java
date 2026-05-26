package com.fanpay.transaction.core.exceptions;

import org.springframework.http.HttpStatus;

import com.fanpay.transaction.common.exceptions.BusinessException;

public class TransactionFailedException extends BusinessException {
    public TransactionFailedException(String message) {
        super(message, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    public TransactionFailedException(String message, Throwable cause) {
        super(message, HttpStatus.INTERNAL_SERVER_ERROR, cause);
    }
}
