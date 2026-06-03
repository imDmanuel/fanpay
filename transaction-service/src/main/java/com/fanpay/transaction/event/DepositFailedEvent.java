package com.fanpay.transaction.event;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

public record DepositFailedEvent(
  UUID transactionId,
  UUID userId,
  String email,
  String fullName,
  Currency currency,
  BigDecimal amount,
  String failureReason
) {
}
