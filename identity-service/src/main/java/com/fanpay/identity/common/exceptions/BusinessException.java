package com.fanpay.identity.common.exceptions;

import java.util.Objects;

import org.springframework.http.HttpStatus;

public abstract class BusinessException extends RuntimeException {
    private final HttpStatus status;

    protected BusinessException(String message, HttpStatus status) {
        super(message);
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public HttpStatus getStatus() {
        return status;
    }
}
