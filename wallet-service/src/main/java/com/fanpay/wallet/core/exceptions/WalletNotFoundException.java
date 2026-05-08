package com.fanpay.wallet.core.exceptions;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.fanpay.wallet.common.exceptions.BusinessException;

public class WalletNotFoundException extends BusinessException {
    public WalletNotFoundException(UUID userId) {
        super("Wallet not found for userId: " + userId, HttpStatus.NOT_FOUND);
    }
}
