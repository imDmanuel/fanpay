package com.fanpay.transaction.outbox;

import java.util.Currency;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.events.FanpayEventType;
import com.fanpay.transaction.client.IdentityClient;
import com.fanpay.transaction.client.dto.UserProfileResponse;
import com.fanpay.transaction.core.Transaction;
import com.fanpay.transaction.event.TransferFailedEvent;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransferFailedOutboxWriter {

  private final OutboxEventRepository outboxEventRepository;
  private final ObjectMapper objectMapper;
  private final IdentityClient identityClient;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void write(Transaction senderTransaction, String failureReason) {
    UserProfileResponse sender = identityClient.getUser(senderTransaction.getUserId());

    UUID transferId = requireTransferGroupId(senderTransaction);

    TransferFailedEvent event = new TransferFailedEvent(
      transferId,
      senderTransaction.getAmount(),
      Currency.getInstance(senderTransaction.getCurrency().name()),
      senderTransaction.getUserId(),
      sender.email(),
      sender.fullName(),
      failureReason
    );

    saveOutbox(transferId, FanpayEventType.TRANSFER_FAILED, objectMapper.valueToTree(event));
  }

  private void saveOutbox(UUID aggregateId, FanpayEventType eventType, JsonNode payload) {
    outboxEventRepository.save(OutboxEvent.builder()
      .id(UUID.randomUUID())
      .aggregateId(aggregateId.toString())
      .eventType(eventType.eventType())
      .payload(payload)
      .published(false)
      .build());
  }

  private static UUID requireTransferGroupId(Transaction transaction) {
    if (transaction.getTransferGroupId() == null) {
      throw new IllegalStateException(
        "Transfer transaction " + transaction.getId() + " has no transferGroupId");
    }
    return transaction.getTransferGroupId();
  }
}
