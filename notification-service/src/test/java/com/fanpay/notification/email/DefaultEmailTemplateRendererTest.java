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
  void rendersDepositCompletedEmail() {
    EmailMessage message = renderer.render(TestFixtures.depositCompletedPlan());

    assertThat(message.subject()).isEqualTo("Deposit Completed");
    assertThat(message.body()).contains("Your deposit has been completed");
    assertThat(message.body()).contains("250.00");
  }

  @Test
  void rendersDepositFailedEmail() {
    EmailMessage message = renderer.render(TestFixtures.depositFailedPlan());

    assertThat(message.subject()).isEqualTo("Deposit Failed");
    assertThat(message.body()).contains("Your deposit could not be completed");
    assertThat(message.body()).contains(TestFixtures.FAILURE_REASON);
  }

  @Test
  void rendersTransferFailedEmail() {
    EmailMessage message = renderer.render(TestFixtures.transferFailedPlan());

    assertThat(message.subject()).isEqualTo("Transfer Failed");
    assertThat(message.body()).contains("Your transfer could not be completed");
    assertThat(message.body()).contains(TestFixtures.FAILURE_REASON);
  }

  @Test
  void rejectsMismatchedTemplateData() {
    NotificationPlan plan = new NotificationPlan(
      TestFixtures.USER_ID,
      com.fanpay.notification.core.NotificationChannel.EMAIL,
      TestFixtures.EVENT_TYPE,
      TestFixtures.REFERENCE_ID,
      EmailTemplateKey.DEPOSIT_COMPLETED_EMAIL,
      TestFixtures.welcomeEmailPlan().payload(),
      TestFixtures.welcomeEmailPlan().templateData()
    );

    assertThatThrownBy(() -> renderer.render(plan))
      .isInstanceOf(IllegalArgumentException.class)
      .hasMessage("Template DEPOSIT_COMPLETED_EMAIL requires DepositCompletedEmailTemplateData");
  }
}
