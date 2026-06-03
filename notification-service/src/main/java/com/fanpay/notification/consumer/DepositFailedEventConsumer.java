package com.fanpay.notification.consumer;

import com.fanpay.events.FanpayKafkaTopics;
import com.fanpay.notification.core.NotificationService;
import com.fanpay.notification.dto.DepositFailedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DepositFailedEventConsumer {

  private final NotificationService notificationService;

  @KafkaListener(
    topics = FanpayKafkaTopics.DEPOSIT_FAILED,
    groupId = "notification-service",
    properties = {
      "spring.json.value.default.type=com.fanpay.notification.dto.DepositFailedEvent"
    }
  )
  public void onDepositFailed(DepositFailedEvent event) {
    log.info("Received DepositFailedEvent for userId={} transactionId={}",
      event.userId(), event.transactionId());
    notificationService.handle(event);
  }
}
