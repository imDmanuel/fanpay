package com.fanpay.notification.email;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.core.Notification;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.event.NotificationPlan;

class EmailNotificationServiceTest {

  private final EmailProvider emailProvider = Mockito.mock(EmailProvider.class);
  private final EmailNotificationContentRenderer emailNotificationContentRenderer =
    Mockito.mock(EmailNotificationContentRenderer.class);
  private final EmailNotificationService emailNotificationService =
    new EmailNotificationService(emailProvider, emailNotificationContentRenderer);

  @Test
  void rendersAndSendsEmailMessage() {
    Notification notification = TestFixtures.notification(
      NotificationChannel.EMAIL,
      com.fanpay.notification.core.NotificationStatus.PROCESSING);
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();
    NotificationContent content = new NotificationContent(
      TestFixtures.EMAIL, "Welcome to Fanpay", "Hello", "/dashboard");

    when(emailNotificationContentRenderer.render(
      plan.templateKey(), plan.payload())).thenReturn(content);

    emailNotificationService.send(notification, plan);

    ArgumentCaptor<EmailMessage> messageCaptor = ArgumentCaptor.forClass(EmailMessage.class);
    verify(emailProvider).send(messageCaptor.capture());
    verify(emailNotificationContentRenderer).render(
      eq(plan.templateKey()), eq(plan.payload()));
    org.assertj.core.api.Assertions.assertThat(messageCaptor.getValue())
      .isEqualTo(new EmailMessage(TestFixtures.EMAIL, "Welcome to Fanpay", "Hello"));
  }
}
