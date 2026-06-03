package com.fanpay.notification.event;

import java.util.List;

import com.fanpay.events.FanpayEventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.email.EmailTemplateKey;
import com.fanpay.notification.email.WelcomeEmailTemplateData;
import com.fanpay.notification.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserRegisteredNotificationEventHandler implements NotificationEventHandler<UserRegisteredEvent> {

  private final ObjectMapper objectMapper;

  @Override
  public Class<UserRegisteredEvent> eventClass() {
    return UserRegisteredEvent.class;
  }

  @Override
  public List<NotificationPlan> plan(UserRegisteredEvent event) {
    return List.of(
      new NotificationPlan(
        event.userId(),
        NotificationChannel.EMAIL,
        FanpayEventType.USER_REGISTERED.eventType(),
        event.userId().toString(),
        EmailTemplateKey.WELCOME_EMAIL,
        objectMapper.valueToTree(event),
        new WelcomeEmailTemplateData(event.email(), event.fullName())
      )
    );
  }
}
