package com.fanpay.notification.dto;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

public record TransferFailedEvent(
  UUID transferId,
  BigDecimal amount,
  Currency currency,
  UUID senderUserId,
  String senderEmail,
  String senderFullName,
  String failureReason
) {
}
