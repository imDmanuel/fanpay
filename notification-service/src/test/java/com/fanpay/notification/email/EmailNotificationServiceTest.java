package com.fanpay.notification.email;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.core.Notification;
import com.fanpay.notification.event.NotificationPlan;

class EmailNotificationServiceTest {

  private final EmailProvider emailProvider = Mockito.mock(EmailProvider.class);
  private final EmailTemplateRenderer emailTemplateRenderer = Mockito.mock(EmailTemplateRenderer.class);
  private final EmailNotificationService emailNotificationService = new EmailNotificationService(emailProvider, emailTemplateRenderer);

  @Test
  void rendersAndSendsEmailMessage() {
    Notification notification = TestFixtures.notification(com.fanpay.notification.core.NotificationChannel.EMAIL, com.fanpay.notification.core.NotificationStatus.PROCESSING);
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();
    EmailMessage emailMessage = new EmailMessage(TestFixtures.EMAIL, "Welcome to Fanpay", "Hello");

    when(emailTemplateRenderer.render(plan)).thenReturn(emailMessage);

    emailNotificationService.send(notification, plan);

    ArgumentCaptor<EmailMessage> messageCaptor = ArgumentCaptor.forClass(EmailMessage.class);
    verify(emailProvider).send(messageCaptor.capture());
    verify(emailTemplateRenderer).render(plan);
    org.assertj.core.api.Assertions.assertThat(messageCaptor.getValue()).isEqualTo(emailMessage);
  }
}
