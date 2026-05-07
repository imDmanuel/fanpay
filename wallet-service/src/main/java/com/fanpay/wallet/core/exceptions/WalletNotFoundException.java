package com.fanpay.wallet.core.exceptions;

import com.fanpay.wallet.common.exceptions.BusinessException;

public class WalletNotFoundException extends BusinessException {
    public WalletNotFoundException(String userId) {
        super("Wallet not found for userId: " + userId);
    }
}
