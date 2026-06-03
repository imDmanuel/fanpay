package com.fanpay.notification.consumer;

import com.fanpay.events.FanpayKafkaTopics;
import com.fanpay.notification.core.NotificationService;
import com.fanpay.notification.dto.DepositCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DepositCompletedEventConsumer {

  private final NotificationService notificationService;

  @KafkaListener(
    topics = FanpayKafkaTopics.DEPOSIT_COMPLETED,
    groupId = "notification-service",
    properties = {
      "spring.json.value.default.type=com.fanpay.notification.dto.DepositCompletedEvent"
    }
  )
  public void onDepositCompleted(DepositCompletedEvent event) {
    log.info("Received DepositCompletedEvent for userId={} transactionId={}",
      event.userId(), event.transactionId());
    notificationService.handle(event);
  }
}
