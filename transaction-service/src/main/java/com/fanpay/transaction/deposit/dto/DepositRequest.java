package com.fanpay.transaction.deposit.dto;

import java.math.BigDecimal;

import com.fanpay.transaction.common.Currency;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DepositRequest(
    @NotNull Currency currency,
    @NotBlank String idempotencyKey,
    @NotNull @Positive BigDecimal amount) {

}
