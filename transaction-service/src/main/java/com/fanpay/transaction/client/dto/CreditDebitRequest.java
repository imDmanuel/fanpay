package com.fanpay.transaction.client.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreditDebitRequest(
        @Positive @NotNull BigDecimal amount) {

}