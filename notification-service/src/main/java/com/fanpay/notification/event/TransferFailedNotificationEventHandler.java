package com.fanpay.notification.event;

import java.util.List;

import org.springframework.stereotype.Component;

import com.fanpay.events.FanpayEventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.dto.TransferFailedEvent;
import com.fanpay.notification.email.EmailTemplateKey;
import com.fanpay.notification.email.TransferFailedEmailTemplateData;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class TransferFailedNotificationEventHandler implements NotificationEventHandler<TransferFailedEvent> {

  private final ObjectMapper objectMapper;

  @Override
  public Class<TransferFailedEvent> eventClass() {
    return TransferFailedEvent.class;
  }

  @Override
  public List<NotificationPlan> plan(TransferFailedEvent event) {
    String currencyCode = event.currency().getCurrencyCode();

    return List.of(
      new NotificationPlan(
        event.senderUserId(),
        NotificationChannel.EMAIL,
        FanpayEventType.TRANSFER_FAILED.eventType(),
        event.transferId().toString(),
        EmailTemplateKey.TRANSFER_FAILED_EMAIL,
        objectMapper.valueToTree(event),
        new TransferFailedEmailTemplateData(
          event.senderEmail(),
          event.senderFullName(),
          event.amount(),
          currencyCode,
          event.transferId(),
          event.senderUserId(),
          event.failureReason()
        )
      )
    );
  }
}
