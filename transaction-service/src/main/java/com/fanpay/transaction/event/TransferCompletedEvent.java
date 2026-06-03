package com.fanpay.transaction.event;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

/** {@code transferId} is the shared {@code transfer_group_id} for both ledger rows. */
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
