package com.fanpay.notification.kafka;

import com.fanpay.events.FanpayKafkaTopics;
import com.fanpay.notification.core.NotificationService;
import com.fanpay.notification.dto.DepositCompletedEvent;
import com.fanpay.notification.dto.DepositFailedEvent;
import com.fanpay.notification.dto.TransferCompletedEvent;
import com.fanpay.notification.dto.TransferFailedEvent;
import com.fanpay.notification.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationKafkaConsumer {

  private final NotificationService notificationService;

  @KafkaListener(topics = FanpayKafkaTopics.USER_REGISTERED, groupId = "notification-service")
  public void onUserRegistered(UserRegisteredEvent event) {
    log.info("Received UserRegisteredEvent for notification processing");
    notificationService.onUserRegistered(event);
  }

  @KafkaListener(topics = FanpayKafkaTopics.DEPOSIT_COMPLETED, groupId = "notification-service")
  public void onDepositCompleted(DepositCompletedEvent event) {
    log.info("Received DepositCompletedEvent for notification processing");
    notificationService.onDepositCompleted(event);
  }

  @KafkaListener(topics = FanpayKafkaTopics.DEPOSIT_FAILED, groupId = "notification-service")
  public void onDepositFailed(DepositFailedEvent event) {
    log.info("Received DepositFailedEvent for notification processing");
    notificationService.onDepositFailed(event);
  }

  @KafkaListener(topics = FanpayKafkaTopics.TRANSFER_COMPLETED, groupId = "notification-service")
  public void onTransferCompleted(TransferCompletedEvent event) {
    log.info("Received TransferCompletedEvent for notification processing");
    notificationService.onTransferCompleted(event);
  }

  @KafkaListener(topics = FanpayKafkaTopics.TRANSFER_FAILED, groupId = "notification-service")
  public void onTransferFailed(TransferFailedEvent event) {
    log.info("Received TransferFailedEvent for notification processing");
    notificationService.onTransferFailed(event);
  }
}
