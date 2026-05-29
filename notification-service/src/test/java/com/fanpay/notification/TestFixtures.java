package com.fanpay.notification;

import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.Notification;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.core.NotificationStatus;
import com.fanpay.notification.dto.UserRegisteredEvent;
import com.fanpay.notification.event.NotificationPlan;

public final class TestFixtures {

  public static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  public static final String EMAIL = "ava@example.com";
  public static final String FULL_NAME = "Ava Okafor";
  public static final String EVENT_TYPE = "UserRegistered";
  public static final String REFERENCE_ID = USER_ID.toString();
  public static final String TEMPLATE_KEY = "WELCOME_EMAIL";

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  private TestFixtures() {
  }

  public static UserRegisteredEvent userRegisteredEvent() {
    return new UserRegisteredEvent(USER_ID, EMAIL, FULL_NAME);
  }

  public static NotificationPlan welcomeEmailPlan() {
    return new NotificationPlan(
      USER_ID,
      NotificationChannel.EMAIL,
      EVENT_TYPE,
      REFERENCE_ID,
      TEMPLATE_KEY,
      OBJECT_MAPPER.valueToTree(userRegisteredEvent()),
      Map.of(
        "fullName", FULL_NAME,
        "email", EMAIL
      )
    );
  }

  public static Notification notification(NotificationChannel channel, NotificationStatus status) {
    return Notification.builder()
      .id(UUID.fromString("22222222-2222-2222-2222-222222222222"))
      .userId(USER_ID)
      .channel(channel)
      .status(status)
      .eventType(EVENT_TYPE)
      .referenceId(REFERENCE_ID)
      .payload(OBJECT_MAPPER.valueToTree(userRegisteredEvent()))
      .retryCount(0)
      .build();
  }

  public static Notification copy(Notification notification) {
    return Notification.builder()
      .id(notification.getId())
      .userId(notification.getUserId())
      .channel(notification.getChannel())
      .status(notification.getStatus())
      .eventType(notification.getEventType())
      .referenceId(notification.getReferenceId())
      .payload(notification.getPayload())
      .retryCount(notification.getRetryCount())
      .sentAt(notification.getSentAt())
      .build();
  }
}
