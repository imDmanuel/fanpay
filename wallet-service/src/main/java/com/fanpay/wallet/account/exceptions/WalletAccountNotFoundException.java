package com.fanpay.wallet.account.exceptions;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.fanpay.wallet.common.Currency;
import com.fanpay.wallet.common.exceptions.BusinessException;

public class WalletAccountNotFoundException extends BusinessException {
    public WalletAccountNotFoundException(UUID userId, Currency currency) {
        super(currency + " account not found for userId: " + userId, HttpStatus.NOT_FOUND);
    }

    public WalletAccountNotFoundException(UUID accountId) {
        super("Account with ID=" + accountId + " not found", HttpStatus.NOT_FOUND);
    }
}
