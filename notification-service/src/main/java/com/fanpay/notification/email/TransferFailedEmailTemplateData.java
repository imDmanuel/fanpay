package com.fanpay.notification.email;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferFailedEmailTemplateData(
  String email,
  String fullName,
  BigDecimal amount,
  String currency,
  UUID transferId,
  UUID userId,
  String failureReason
) implements EmailTemplateData {
}
