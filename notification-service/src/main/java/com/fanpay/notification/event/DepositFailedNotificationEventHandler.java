package com.fanpay.notification.event;

import java.util.List;

import org.springframework.stereotype.Component;

import com.fanpay.events.FanpayEventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.dto.DepositFailedEvent;
import com.fanpay.notification.email.DepositFailedEmailTemplateData;
import com.fanpay.notification.email.EmailTemplateKey;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DepositFailedNotificationEventHandler implements NotificationEventHandler<DepositFailedEvent> {

  private final ObjectMapper objectMapper;

  @Override
  public Class<DepositFailedEvent> eventClass() {
    return DepositFailedEvent.class;
  }

  @Override
  public List<NotificationPlan> plan(DepositFailedEvent event) {
    return List.of(
      new NotificationPlan(
        event.userId(),
        NotificationChannel.EMAIL,
        FanpayEventType.DEPOSIT_FAILED.eventType(),
        event.transactionId().toString(),
        EmailTemplateKey.DEPOSIT_FAILED_EMAIL,
        objectMapper.valueToTree(event),
        new DepositFailedEmailTemplateData(
          event.email(),
          event.fullName(),
          event.amount(),
          event.currency().getCurrencyCode(),
          event.transactionId(),
          event.userId(),
          event.failureReason()
        )
      )
    );
  }
}
