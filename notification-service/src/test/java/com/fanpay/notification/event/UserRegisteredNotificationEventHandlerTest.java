package com.fanpay.notification.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.core.NotificationChannel;

class UserRegisteredNotificationEventHandlerTest {

  private final UserRegisteredNotificationEventHandler handler = new UserRegisteredNotificationEventHandler(new ObjectMapper());

  @Test
  void createsWelcomeEmailPlan() {
    NotificationPlan plan = handler.plan(TestFixtures.userRegisteredEvent()).get(0);

    assertThat(plan.userId()).isEqualTo(TestFixtures.USER_ID);
    assertThat(plan.channel()).isEqualTo(NotificationChannel.EMAIL);
    assertThat(plan.eventType()).isEqualTo("UserRegistered");
    assertThat(plan.referenceId()).isEqualTo(TestFixtures.USER_ID.toString());
    assertThat(plan.templateKey()).isEqualTo("WELCOME_EMAIL");
    assertThat(plan.templateVariables()).containsEntry("fullName", TestFixtures.FULL_NAME);
    assertThat(plan.templateVariables()).containsEntry("email", TestFixtures.EMAIL);
    assertThat(plan.payload().get("email").asText()).isEqualTo(TestFixtures.EMAIL);
  }
}
