package com.fanpay.transaction.core.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.fanpay.transaction.common.Currency;
import com.fanpay.transaction.common.TransactionStatus;
import com.fanpay.transaction.common.TransactionType;

public record TransactionResponse(
		UUID id,
    UUID userId,
    UUID transferGroupId,
		Currency currency,
		BigDecimal amount,
		TransactionStatus status,
		TransactionType type,
    Map<String, Object> metadata,
		Instant createdAt) {

}
