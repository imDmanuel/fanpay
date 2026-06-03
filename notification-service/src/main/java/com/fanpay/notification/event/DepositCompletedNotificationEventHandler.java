package com.fanpay.notification.event;

import java.util.List;

import org.springframework.stereotype.Component;

import com.fanpay.events.FanpayEventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.dto.DepositCompletedEvent;
import com.fanpay.notification.email.DepositCompletedEmailTemplateData;
import com.fanpay.notification.email.EmailTemplateKey;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class DepositCompletedNotificationEventHandler implements NotificationEventHandler<DepositCompletedEvent> {

  private final ObjectMapper objectMapper;

  @Override
  public Class<DepositCompletedEvent> eventClass() {
    return DepositCompletedEvent.class;
  }

  @Override
  public List<NotificationPlan> plan(DepositCompletedEvent event) {
    return List.of(
      new NotificationPlan(
        event.userId(),
        NotificationChannel.EMAIL,
        FanpayEventType.DEPOSIT_COMPLETED.eventType(),
        event.transactionId().toString(),
        EmailTemplateKey.DEPOSIT_COMPLETED_EMAIL,
        objectMapper.valueToTree(event),
        new DepositCompletedEmailTemplateData(
          event.email(),
          event.fullName(),
          event.amount(),
          event.currency().getCurrencyCode(),
          event.transactionId(),
          event.userId()
        )
      )
    );
  }
}
