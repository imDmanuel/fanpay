package com.fanpay.notification.email;

import java.math.BigDecimal;
import java.util.UUID;

public record DepositCompletedEmailTemplateData(
  String email,
  String fullName,
  BigDecimal amount,
  String currency,
  UUID transactionId,
  UUID userId
) implements EmailTemplateData {
}
