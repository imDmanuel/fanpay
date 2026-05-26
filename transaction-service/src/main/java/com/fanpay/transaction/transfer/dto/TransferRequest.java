package com.fanpay.transaction.transfer.dto;

import java.math.BigDecimal;
import java.util.UUID;

import com.fanpay.transaction.common.Currency;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TransferRequest(
		@NotNull UUID receiverUserId,
		@NotNull Currency currency,
		@Positive @NotNull BigDecimal amount,
		@NotBlank String idempotencyKey,
		String description) {

}
