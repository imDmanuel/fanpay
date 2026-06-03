package com.fanpay.notification.email;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferReceivedEmailTemplateData(
  String email,
  String fullName,
  BigDecimal amount,
  String currency,
  UUID transferId,
  String counterpartyName
) implements EmailTemplateData {
}
