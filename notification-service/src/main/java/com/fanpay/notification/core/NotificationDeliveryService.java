package com.fanpay.notification.core;

import java.time.Instant;

import org.springframework.stereotype.Service;

import com.fanpay.notification.event.NotificationPlan;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDeliveryService {

  private final NotificationRepository notificationRepository;

  public NotificationPlan toPlan(Notification notification) {
    return new NotificationPlan(
      notification.getUserId(),
      notification.getChannel(),
      notification.getEventType(),
      notification.getReferenceId(),
      notification.getTemplateKey(),
      notification.getPayload(),
      notification.getExpiresAt()
    );
  }

  public void deliver(
    Notification notification,
    NotificationPlan plan,
    NotificationDispatcher notificationDispatcher
  ) {
    if (notification.isExpired(Instant.now())) {
      notification.setStatus(NotificationStatus.EXPIRED);
      notificationRepository.save(notification);
      log.info("Notification expired before delivery userId={} channel={} referenceId={}",
        plan.userId(), plan.channel(), plan.referenceId());
      return;
    }

    try {
      notification.setStatus(NotificationStatus.PROCESSING);
      notificationRepository.save(notification);

      notificationDispatcher.dispatch(notification, plan);

      if (notification.getStatus() == NotificationStatus.SKIPPED) {
        notificationRepository.save(notification);
        log.info("Notification skipped for userId={} notificationId={} channel={}",
          plan.userId(), notification.getId(), plan.channel());
        return;
      }

      notification.setStatus(NotificationStatus.SENT);
      notification.setSentAt(Instant.now());
      notificationRepository.save(notification);

      log.info("Notification sent successfully for userId={} notificationId={}",
        plan.userId(), notification.getId());
    } catch (Exception ex) {
      notification.setStatus(NotificationStatus.FAILED);
      notification.setRetryCount(notification.getRetryCount() + 1);
      notificationRepository.save(notification);

      log.error("Failed to send notification for userId={} notificationId={} error={}",
        plan.userId(), notification.getId(), ex.getMessage(), ex);
      throw ex;
    }
  }
}
