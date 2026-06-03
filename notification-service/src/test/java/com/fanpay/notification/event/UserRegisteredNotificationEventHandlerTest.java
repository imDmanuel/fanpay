package com.fanpay.notification.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.email.EmailTemplateKey;
import com.fanpay.notification.email.WelcomeEmailTemplateData;

class UserRegisteredNotificationEventHandlerTest {

  private final UserRegisteredNotificationEventHandler handler = new UserRegisteredNotificationEventHandler(new ObjectMapper());

  @Test
  void createsWelcomeEmailPlan() {
    NotificationPlan plan = handler.plan(TestFixtures.userRegisteredEvent()).get(0);

    assertThat(plan.userId()).isEqualTo(TestFixtures.USER_ID);
    assertThat(plan.channel()).isEqualTo(NotificationChannel.EMAIL);
    assertThat(plan.eventType()).isEqualTo("UserRegistered");
    assertThat(plan.referenceId()).isEqualTo(TestFixtures.USER_ID.toString());
    assertThat(plan.templateKey()).isEqualTo(EmailTemplateKey.WELCOME_EMAIL);
    assertThat(plan.templateData()).isInstanceOf(WelcomeEmailTemplateData.class);
    WelcomeEmailTemplateData data = (WelcomeEmailTemplateData) plan.templateData();
    assertThat(data.fullName()).isEqualTo(TestFixtures.FULL_NAME);
    assertThat(data.email()).isEqualTo(TestFixtures.EMAIL);
    assertThat(plan.payload().get("email").asText()).isEqualTo(TestFixtures.EMAIL);
  }
}
