package com.fanpay.identity.auth.exceptions;

import org.springframework.http.HttpStatus;

import com.fanpay.identity.common.exceptions.BusinessException;

public class EmailAlreadyRegisteredException extends BusinessException {
    public EmailAlreadyRegisteredException(String email) {
        super("Email already registered: " + email, HttpStatus.CONFLICT);
    }
}
