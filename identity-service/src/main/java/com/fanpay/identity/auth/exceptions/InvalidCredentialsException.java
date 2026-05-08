package com.fanpay.identity.auth.exceptions;

import org.springframework.http.HttpStatus;

import com.fanpay.identity.common.exceptions.BusinessException;

public class InvalidCredentialsException extends BusinessException {
    public InvalidCredentialsException() {
        super("Invalid credentials", HttpStatus.UNAUTHORIZED);
    }
}
