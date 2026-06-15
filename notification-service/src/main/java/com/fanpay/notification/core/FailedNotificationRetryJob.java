package com.fanpay.notification.core;

import java.time.Instant;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.fanpay.notification.event.NotificationPlan;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class FailedNotificationRetryJob {

  private static final int MAX_RETRY_COUNT = 3;

  private final NotificationRepository notificationRepository;
  private final NotificationDispatcher notificationDispatcher;
  private final NotificationDeliveryService notificationDeliveryService;

  @Scheduled(fixedDelay = 60_000)
  public void retryFailedEmails() {
    List<Notification> failed = notificationRepository.findByStatusAndChannelAndRetryCountLessThan(
      NotificationStatus.FAILED, NotificationChannel.EMAIL, MAX_RETRY_COUNT);

    for (Notification notification : failed) {
      if (notification.isExpired(Instant.now())) {
        notification.setStatus(NotificationStatus.EXPIRED);
        notificationRepository.save(notification);
        continue;
      }

      if (inAppAlreadyRead(notification)) {
        notification.setStatus(NotificationStatus.SKIPPED);
        notificationRepository.save(notification);
        log.info("Skipping push/email retry — in-app already read notificationId={}", notification.getId());
        continue;
      }

      try {
        notification.setStatus(NotificationStatus.RETRYING);
        notificationRepository.save(notification);
        NotificationPlan plan = notificationDeliveryService.toPlan(notification);
        notificationDeliveryService.deliver(notification, plan, notificationDispatcher);
      } catch (Exception ex) {
        log.error("Scheduled retry failed for notificationId={}", notification.getId(), ex);
      }
    }
  }

  private boolean inAppAlreadyRead(Notification notification) {
    return notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
        notification.getUserId(),
        NotificationChannel.IN_APP,
        notification.getEventType(),
        notification.getReferenceId()
      )
      .map(inApp -> inApp.getReadAt() != null)
      .orElse(false);
  }
}
