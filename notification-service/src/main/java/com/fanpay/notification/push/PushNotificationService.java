package com.fanpay.notification.push;

import org.springframework.stereotype.Service;

import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.core.Notification;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.core.NotificationChannelHandler;
import com.fanpay.notification.core.NotificationStatus;
import com.fanpay.notification.event.NotificationPlan;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PushNotificationService implements NotificationChannelHandler {

  private final DeviceTokenRepository deviceTokenRepository;
  private final PushProvider pushProvider;
  private final PushNotificationContentRenderer pushNotificationContentRenderer;

  @Override
  public NotificationChannel channel() {
    return NotificationChannel.PUSH;
  }

  @Override
  public void send(Notification notification, NotificationPlan plan) {
    var tokens = deviceTokenRepository.findByUserId(plan.userId());
    if (tokens.isEmpty()) {
      log.debug("No push tokens for userId={}, skipping push", plan.userId());
      notification.setStatus(NotificationStatus.SKIPPED);
      return;
    }

    NotificationContent content = pushNotificationContentRenderer.render(
      plan.templateKey(), plan.payload());
    pushProvider.send(tokens, content);
  }
}
