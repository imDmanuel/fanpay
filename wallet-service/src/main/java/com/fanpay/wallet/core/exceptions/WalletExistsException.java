package com.fanpay.wallet.core.exceptions;

import com.fanpay.wallet.common.exceptions.BusinessException;

public class WalletExistsException extends BusinessException {
    public WalletExistsException(String userId) {
        super("Wallet already exists for userId: " + userId);
    }
}
