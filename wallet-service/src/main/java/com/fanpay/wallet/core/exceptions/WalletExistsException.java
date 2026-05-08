package com.fanpay.wallet.core.exceptions;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.fanpay.wallet.common.exceptions.BusinessException;

public class WalletExistsException extends BusinessException {
    public WalletExistsException(UUID userId) {
        super("Wallet already exists for userId: " + userId, HttpStatus.CONFLICT);
    }
}
