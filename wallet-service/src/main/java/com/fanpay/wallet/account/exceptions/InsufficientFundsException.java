package com.fanpay.wallet.account.exceptions;

import org.springframework.http.HttpStatus;

import com.fanpay.wallet.common.exceptions.BusinessException;

public class InsufficientFundsException extends BusinessException {
    public InsufficientFundsException() {
        super("Insufficient funds to perform this action.", HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
