package com.fanpay.wallet.account.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fanpay.wallet.common.Currency;

public record WalletAccountResponse(
        UUID id,
        Currency currency,
        BigDecimal balance,
        Instant createdAt) {
}
