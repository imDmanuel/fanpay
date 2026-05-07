package com.fanpay.wallet.account.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.fanpay.wallet.common.Currency;

public record WalletAccountResponse(
        String id,
        Currency currency,
        BigDecimal balance,
        Instant createdAt) {
}
