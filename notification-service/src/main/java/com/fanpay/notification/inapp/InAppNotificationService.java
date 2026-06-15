package com.fanpay.notification.inapp;

import org.springframework.stereotype.Service;

import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.core.Notification;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.core.NotificationChannelHandler;
import com.fanpay.notification.event.NotificationPlan;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class InAppNotificationService implements NotificationChannelHandler {

  private final InAppSsePublisher inAppSsePublisher;
  private final InAppNotificationContentRenderer inAppNotificationContentRenderer;

  @Override
  public NotificationChannel channel() {
    return NotificationChannel.IN_APP;
  }

  @Override
  public void send(Notification notification, NotificationPlan plan) {
    NotificationContent content = inAppNotificationContentRenderer.render(
      plan.templateKey(), plan.payload());
    notification.setTitle(content.title());
    notification.setBody(content.body());
    notification.setDeepLink(content.deepLink());

    InAppNotificationDto dto = new InAppNotificationDto(
      notification.getId(),
      notification.getUserId(),
      notification.getEventType(),
      notification.getTitle(),
      notification.getBody(),
      notification.getDeepLink(),
      notification.getCreatedAt(),
      notification.getReadAt()
    );

    try {
      inAppSsePublisher.publish(plan.userId(), dto);
    } catch (Exception ex) {
      log.warn("SSE publish failed for userId={} notificationId={} — client can poll inbox",
        plan.userId(), notification.getId(), ex);
    }
  }
}
