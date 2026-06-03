package com.fanpay.notification.event;

import java.util.List;

import org.springframework.stereotype.Component;

import com.fanpay.events.FanpayEventType;
import com.fanpay.events.TransferReferenceIds;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.dto.TransferCompletedEvent;
import com.fanpay.notification.email.EmailTemplateKey;
import com.fanpay.notification.email.TransferReceivedEmailTemplateData;
import com.fanpay.notification.email.TransferSentEmailTemplateData;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class TransferCompletedNotificationEventHandler implements NotificationEventHandler<TransferCompletedEvent> {

  private final ObjectMapper objectMapper;

  @Override
  public Class<TransferCompletedEvent> eventClass() {
    return TransferCompletedEvent.class;
  }

  @Override
  public List<NotificationPlan> plan(TransferCompletedEvent event) {
    String currencyCode = event.currency().getCurrencyCode();

    return List.of(
      new NotificationPlan(
        event.senderUserId(),
        NotificationChannel.EMAIL,
        FanpayEventType.TRANSFER_COMPLETED.eventType(),
        TransferReferenceIds.sent(event.transferId()),
        EmailTemplateKey.TRANSFER_SENT_EMAIL,
        objectMapper.valueToTree(event),
        new TransferSentEmailTemplateData(
          event.senderEmail(),
          event.senderFullName(),
          event.amount(),
          currencyCode,
          event.transferId(),
          event.receiverFullName()
        )
      ),
      new NotificationPlan(
        event.receiverUserId(),
        NotificationChannel.EMAIL,
        FanpayEventType.TRANSFER_COMPLETED.eventType(),
        TransferReferenceIds.received(event.transferId()),
        EmailTemplateKey.TRANSFER_RECEIVED_EMAIL,
        objectMapper.valueToTree(event),
        new TransferReceivedEmailTemplateData(
          event.receiverEmail(),
          event.receiverFullName(),
          event.amount(),
          currencyCode,
          event.transferId(),
          event.senderFullName()
        )
      )
    );
  }
}
