package com.fanpay.notification.email;

import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.core.Notification;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.core.NotificationChannelHandler;
import com.fanpay.notification.event.NotificationPlan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService implements NotificationChannelHandler {

  private final EmailProvider emailProvider;
  private final EmailNotificationContentRenderer emailNotificationContentRenderer;

  @Override
  public NotificationChannel channel() {
    return NotificationChannel.EMAIL;
  }

  @Override
  public void send(Notification notification, NotificationPlan plan) {
    NotificationContent content = emailNotificationContentRenderer.render(
      plan.templateKey(), plan.payload());
    EmailMessage message = new EmailMessage(content.recipientEmail(), content.title(), content.body());
    emailProvider.send(message);
    log.info("Email notification processed for userId={} notificationId={} templateKey={}",
      plan.userId(), notification.getId(), plan.templateKey());
  }
}
