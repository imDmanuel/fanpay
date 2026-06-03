package com.fanpay.notification.dto;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

public record TransferCompletedEvent(
  UUID transferId,
  BigDecimal amount,
  Currency currency,
  UUID senderUserId,
  String senderEmail,
  String senderFullName,
  UUID receiverUserId,
  String receiverEmail,
  String receiverFullName
) {
}
