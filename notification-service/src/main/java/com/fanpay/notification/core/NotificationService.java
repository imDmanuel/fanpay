package com.fanpay.notification.core;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.fanpay.events.FanpayEventType;
import com.fanpay.events.TransferReferenceIds;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.content.NotificationTemplateKey;
import com.fanpay.notification.dto.DepositCompletedEvent;
import com.fanpay.notification.dto.DepositFailedEvent;
import com.fanpay.notification.dto.TransferCompletedEvent;
import com.fanpay.notification.dto.TransferFailedEvent;
import com.fanpay.notification.dto.UserRegisteredEvent;
import com.fanpay.notification.event.NotificationPlan;
import com.fanpay.notification.planning.ExpiryRules;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

  private static final List<NotificationStatus> TERMINAL_SKIP_STATUSES = List.of(
    NotificationStatus.SENT,
    NotificationStatus.PROCESSING,
    NotificationStatus.SKIPPED,
    NotificationStatus.EXPIRED
  );

  private final NotificationRepository notificationRepository;
  private final NotificationDispatcher notificationDispatcher;
  private final NotificationDeliveryService notificationDeliveryService;
  private final ObjectMapper objectMapper;
  private final ExpiryRules expiryRules;

  public void onUserRegistered(UserRegisteredEvent event) {
    JsonNode payload = objectMapper.valueToTree(event);
    String eventType = FanpayEventType.USER_REGISTERED.eventType();
    processPlans(forUser(
      event.userId(),
      eventType,
      event.userId().toString(),
      NotificationTemplateKey.WELCOME_EMAIL,
      payload,
      NotificationChannel.EMAIL,
      NotificationChannel.IN_APP
    ));
  }

  public void onDepositCompleted(DepositCompletedEvent event) {
    JsonNode payload = objectMapper.valueToTree(event);
    String eventType = FanpayEventType.DEPOSIT_COMPLETED.eventType();
    processPlans(forUser(
      event.userId(),
      eventType,
      event.transactionId().toString(),
      NotificationTemplateKey.DEPOSIT_COMPLETED_EMAIL,
      payload,
      NotificationChannel.EMAIL,
      NotificationChannel.IN_APP,
      NotificationChannel.PUSH
    ));
  }

  public void onDepositFailed(DepositFailedEvent event) {
    JsonNode payload = objectMapper.valueToTree(event);
    String eventType = FanpayEventType.DEPOSIT_FAILED.eventType();
    processPlans(forUser(
      event.userId(),
      eventType,
      event.transactionId().toString(),
      NotificationTemplateKey.DEPOSIT_FAILED_EMAIL,
      payload,
      NotificationChannel.EMAIL,
      NotificationChannel.IN_APP,
      NotificationChannel.PUSH
    ));
  }

  public void onTransferCompleted(TransferCompletedEvent event) {
    JsonNode payload = objectMapper.valueToTree(event);
    String eventType = FanpayEventType.TRANSFER_COMPLETED.eventType();

    processPlans(Stream.concat(
      forUser(
        event.senderUserId(),
        eventType,
        TransferReferenceIds.sent(event.transferId()),
        NotificationTemplateKey.TRANSFER_SENT_EMAIL,
        payload,
        NotificationChannel.EMAIL,
        NotificationChannel.IN_APP,
        NotificationChannel.PUSH
      ).stream(),
      forUser(
        event.receiverUserId(),
        eventType,
        TransferReferenceIds.received(event.transferId()),
        NotificationTemplateKey.TRANSFER_RECEIVED_EMAIL,
        payload,
        NotificationChannel.EMAIL,
        NotificationChannel.IN_APP,
        NotificationChannel.PUSH
      ).stream()
    ).toList());
  }

  public void onTransferFailed(TransferFailedEvent event) {
    JsonNode payload = objectMapper.valueToTree(event);
    processPlans(forUser(
      event.senderUserId(),
      FanpayEventType.TRANSFER_FAILED.eventType(),
      event.transferId().toString(),
      NotificationTemplateKey.TRANSFER_FAILED_EMAIL,
      payload,
      NotificationChannel.EMAIL,
      NotificationChannel.IN_APP,
      NotificationChannel.PUSH
    ));
  }

  private void processPlans(List<NotificationPlan> plans) {
    for (NotificationPlan plan : plans) {
      try {
        handlePlan(plan);
      } catch (Exception ex) {
        log.error("Failed to process plan userId={} channel={} eventType={} referenceId={}",
          plan.userId(), plan.channel(), plan.eventType(), plan.referenceId(), ex);
      }
    }
  }

  private void handlePlan(NotificationPlan plan) {
    Optional<Notification> existing = notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(),
      plan.channel(),
      plan.eventType(),
      plan.referenceId()
    );

    if (existing.isPresent()) {
      Notification notification = existing.get();
      if (TERMINAL_SKIP_STATUSES.contains(notification.getStatus())) {
        log.info("Skipping notification userId={} eventType={} channel={} status={}",
          plan.userId(), plan.eventType(), plan.channel(), notification.getStatus());
        return;
      }
      if (notification.getStatus() == NotificationStatus.FAILED
        || notification.getStatus() == NotificationStatus.RETRYING) {
        notificationDeliveryService.deliver(notification, plan, notificationDispatcher);
        return;
      }
    }

    Notification notification = notificationRepository.save(Notification.builder()
      .userId(plan.userId())
      .channel(plan.channel())
      .status(NotificationStatus.PENDING)
      .eventType(plan.eventType())
      .referenceId(plan.referenceId())
      .templateKey(plan.templateKey())
      .payload(plan.payload())
      .expiresAt(plan.expiresAt())
      .retryCount(0)
      .build());

    notificationDeliveryService.deliver(notification, plan, notificationDispatcher);
  }

  private List<NotificationPlan> forUser(
    UUID userId,
    String eventType,
    String referenceId,
    NotificationTemplateKey templateKey,
    JsonNode payload,
    NotificationChannel... channels
  ) {
    return Arrays.stream(channels)
      .map(channel -> new NotificationPlan(
        userId,
        channel,
        eventType,
        referenceId,
        templateKey,
        payload,
        expiryRules.forChannel(channel, eventType)
      ))
      .toList();
  }
}
