package com.fanpay.notification.consumer;

import com.fanpay.events.FanpayKafkaTopics;
import com.fanpay.notification.core.NotificationService;
import com.fanpay.notification.dto.TransferCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransferCompletedEventConsumer {

  private final NotificationService notificationService;

  @KafkaListener(
    topics = FanpayKafkaTopics.TRANSFER_COMPLETED,
    groupId = "notification-service",
    properties = {
      "spring.json.value.default.type=com.fanpay.notification.dto.TransferCompletedEvent"
    }
  )
  public void onTransferCompleted(TransferCompletedEvent event) {
    log.info("Received TransferCompletedEvent transferId={} sender={} receiver={}",
      event.transferId(), event.senderUserId(), event.receiverUserId());
    notificationService.handle(event);
  }
}
