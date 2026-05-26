package com.fanpay.transaction.core.exceptions;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.fanpay.transaction.common.exceptions.BusinessException;

public class TransactionNotFoundException extends BusinessException {
    public TransactionNotFoundException(UUID transactionId) {
        super("Transaction with id " + transactionId + " not found", HttpStatus.NOT_FOUND);
    }
}
