package com.fanpay.wallet.account.exceptions;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.fanpay.wallet.common.Currency;
import com.fanpay.wallet.common.exceptions.BusinessException;

public class WalletAccountExistsException extends BusinessException {
    public WalletAccountExistsException(UUID walletId, Currency currency) {
        super(currency.toString() + " wallet account for " + walletId + " already exists", HttpStatus.CONFLICT);
    }
}
