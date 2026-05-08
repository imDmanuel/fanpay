package com.fanpay.identity.auth.exceptions;

import org.springframework.http.HttpStatus;

import com.fanpay.identity.common.exceptions.BusinessException;

public class InvalidRefreshTokenException extends BusinessException {
    public InvalidRefreshTokenException() {
        super("Invalid refresh token", HttpStatus.UNAUTHORIZED);
    }
}
