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
import com.fanpay.transaction.event.TransferCompletedEvent;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransferCompletedOutboxWriter {

  private final OutboxEventRepository outboxEventRepository;
  private final ObjectMapper objectMapper;
  private final IdentityClient identityClient;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void write(Transaction senderTransaction, Transaction receiverTransaction) {
    UserProfileResponse sender = identityClient.getUser(senderTransaction.getUserId());
    UserProfileResponse receiver = identityClient.getUser(receiverTransaction.getUserId());

    UUID transferId = requireTransferGroupId(senderTransaction);

    TransferCompletedEvent event = new TransferCompletedEvent(
      transferId,
      senderTransaction.getAmount(),
      Currency.getInstance(senderTransaction.getCurrency().name()),
      senderTransaction.getUserId(),
      sender.email(),
      sender.fullName(),
      receiverTransaction.getUserId(),
      receiver.email(),
      receiver.fullName()
    );

    saveOutbox(transferId, FanpayEventType.TRANSFER_COMPLETED, objectMapper.valueToTree(event));
  }

  private static UUID requireTransferGroupId(Transaction transaction) {
    if (transaction.getTransferGroupId() == null) {
      throw new IllegalStateException(
        "Transfer transaction " + transaction.getId() + " has no transferGroupId");
    }
    return transaction.getTransferGroupId();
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
}
