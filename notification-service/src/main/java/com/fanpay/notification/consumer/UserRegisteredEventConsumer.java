package com.fanpay.notification.consumer;

import com.fanpay.events.FanpayKafkaTopics;
import com.fanpay.notification.dto.UserRegisteredEvent;
import com.fanpay.notification.core.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserRegisteredEventConsumer {
  private final NotificationService notificationService;

  @KafkaListener(
    topics = FanpayKafkaTopics.USER_REGISTERED,
    groupId = "notification-service",
    properties = {
      "spring.json.value.default.type=com.fanpay.notification.dto.UserRegisteredEvent"
    }
  )
  public void onUserRegistered(UserRegisteredEvent userRegisteredEvent) {
    log.info("Received UserRegisteredEvent for userId={}", userRegisteredEvent.userId());
    notificationService.handle(userRegisteredEvent);
  }
}
