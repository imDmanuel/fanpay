package com.fanpay.identity.auth.exceptions;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.fanpay.identity.common.exceptions.BusinessException;

public class UserNotFoundException extends BusinessException {
    public UserNotFoundException(UUID userId) {
        super("User not found for id: " + userId, HttpStatus.UNAUTHORIZED);
    }
}
