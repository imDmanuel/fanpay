package com.fanpay.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.event.NotificationPlan;

class DefaultEmailTemplateRendererTest {

  private final DefaultEmailTemplateRenderer renderer = new DefaultEmailTemplateRenderer();

  @Test
  void rendersWelcomeEmailFromTemplateVariables() {
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();

    EmailMessage message = renderer.render(plan);

    assertThat(message.to()).isEqualTo(TestFixtures.EMAIL);
    assertThat(message.subject()).isEqualTo("Welcome to Fanpay");
    assertThat(message.body()).contains("Hi Ava Okafor");
    assertThat(message.body()).contains("Welcome to Fanpay");
  }

  @Test
  void rejectsUnknownTemplateKeys() {
    NotificationPlan plan = new NotificationPlan(
      TestFixtures.USER_ID,
      com.fanpay.notification.core.NotificationChannel.EMAIL,
      TestFixtures.EVENT_TYPE,
      TestFixtures.REFERENCE_ID,
      "UNKNOWN_TEMPLATE",
      TestFixtures.welcomeEmailPlan().payload(),
      TestFixtures.welcomeEmailPlan().templateVariables()
    );

    assertThatThrownBy(() -> renderer.render(plan))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("Unknown email template: UNKNOWN_TEMPLATE");
  }
}
