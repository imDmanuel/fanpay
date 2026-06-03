package com.fanpay.notification.email;

import java.math.BigDecimal;
import java.util.UUID;

public record DepositFailedEmailTemplateData(
  String email,
  String fullName,
  BigDecimal amount,
  String currency,
  UUID transactionId,
  UUID userId,
  String failureReason
) implements EmailTemplateData {
}
