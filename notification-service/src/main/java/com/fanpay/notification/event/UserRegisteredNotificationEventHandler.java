package com.fanpay.notification.event;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserRegisteredNotificationEventHandler implements NotificationEventHandler<UserRegisteredEvent> {

  private static final String EVENT_TYPE = "UserRegistered";
  private static final String EMAIL_TEMPLATE = "WELCOME_EMAIL";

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
        EVENT_TYPE,
        event.userId().toString(),
        EMAIL_TEMPLATE,
        objectMapper.valueToTree(event),
        Map.of(
          "fullName", event.fullName(),
          "email", event.email()
        )
      )
    );
  }
}
