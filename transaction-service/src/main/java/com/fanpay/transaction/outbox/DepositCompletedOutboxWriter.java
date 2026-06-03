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
import com.fanpay.transaction.event.DepositCompletedEvent;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DepositCompletedOutboxWriter {

  private final OutboxEventRepository outboxEventRepository;
  private final ObjectMapper objectMapper;
  private final IdentityClient identityClient;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void write(Transaction transaction) {
    UserProfileResponse user = identityClient.getUser(transaction.getUserId());

    DepositCompletedEvent event = new DepositCompletedEvent(
      transaction.getId(),
      transaction.getUserId(),
      user.email(),
      user.fullName(),
      Currency.getInstance(transaction.getCurrency().name()),
      transaction.getAmount()
    );

    saveOutbox(transaction.getId(), FanpayEventType.DEPOSIT_COMPLETED, objectMapper.valueToTree(event));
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
