package com.fanpay.notification.core;

import java.time.Instant;
import java.util.List;

import com.fanpay.notification.event.NotificationEventRouter;
import com.fanpay.notification.event.NotificationPlan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

  private final NotificationRepository notificationRepository;
  private final NotificationDispatcher notificationDispatcher;
  private final NotificationEventRouter notificationEventRouter;

  public void handle(Object event) {
    List<NotificationPlan> plans = notificationEventRouter.route(event);
    for (NotificationPlan plan : plans) {
      handlePlan(plan);
    }
  }

  private void handlePlan(NotificationPlan plan) {
    if (notificationRepository.existsByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(),
      plan.channel(),
      plan.eventType(),
      plan.referenceId()
    )) {
      log.info("Skipping duplicate notification for userId={} eventType={} channel={}",
        plan.userId(), plan.eventType(), plan.channel());
      return;
    }

    Notification notification = notificationRepository.save(Notification.builder()
      .userId(plan.userId())
      .channel(plan.channel())
      .status(NotificationStatus.PENDING)
      .eventType(plan.eventType())
      .referenceId(plan.referenceId())
      .payload(plan.payload())
      .retryCount(0)
      .build());

    try {
      notification.setStatus(NotificationStatus.PROCESSING);
      notificationRepository.save(notification);

      notificationDispatcher.dispatch(notification, plan);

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
