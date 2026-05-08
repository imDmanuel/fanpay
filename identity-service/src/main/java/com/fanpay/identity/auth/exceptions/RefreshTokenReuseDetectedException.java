package com.fanpay.identity.auth.exceptions;

import org.springframework.http.HttpStatus;

import com.fanpay.identity.common.exceptions.BusinessException;

public class RefreshTokenReuseDetectedException extends BusinessException {
    public RefreshTokenReuseDetectedException() {
        super("Refresh token reuse detected", HttpStatus.UNAUTHORIZED);
    }
}
