package com.fanpay.transaction.core.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.fanpay.transaction.common.Currency;

public record WalletAccountResponse(
        UUID id,
        Currency currency,
        BigDecimal balance,
        Instant createdAt) {
}
