package com.fanpay.wallet.account.exceptions;

import com.fanpay.wallet.common.Currency;
import com.fanpay.wallet.common.exceptions.BusinessException;

public class WalletAccountNotFoundException extends BusinessException {
    public WalletAccountNotFoundException(String userId, Currency currency) {
        super(currency + " account not found for userId: " + userId);
    }
}
