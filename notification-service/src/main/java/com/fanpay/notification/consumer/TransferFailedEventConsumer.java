package com.fanpay.notification.consumer;

import com.fanpay.events.FanpayKafkaTopics;
import com.fanpay.notification.core.NotificationService;
import com.fanpay.notification.dto.TransferFailedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransferFailedEventConsumer {

  private final NotificationService notificationService;

  @KafkaListener(
    topics = FanpayKafkaTopics.TRANSFER_FAILED,
    groupId = "notification-service",
    properties = {
      "spring.json.value.default.type=com.fanpay.notification.dto.TransferFailedEvent"
    }
  )
  public void onTransferFailed(TransferFailedEvent event) {
    log.info("Received TransferFailedEvent for senderUserId={} transferId={}",
      event.senderUserId(), event.transferId());
    notificationService.handle(event);
  }
}
