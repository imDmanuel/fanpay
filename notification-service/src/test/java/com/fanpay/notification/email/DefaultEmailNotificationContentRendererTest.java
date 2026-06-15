package com.fanpay.notification.email;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.content.NotificationTemplateKey;
import com.fanpay.notification.content.PayloadDeserializer;
import org.junit.jupiter.api.Test;

class DefaultEmailNotificationContentRendererTest {

  private final DefaultEmailNotificationContentRenderer renderer =
    new DefaultEmailNotificationContentRenderer(new PayloadDeserializer(JsonMapper.builder()
      .enable(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN)
      .build()));

  @Test
  void rendersWelcomeEmailFromPayload() {
    var content = renderer.render(
      NotificationTemplateKey.WELCOME_EMAIL,
      TestFixtures.welcomeEmailPlan().payload());

    assertThat(content.recipientEmail()).isEqualTo(TestFixtures.EMAIL);
    assertThat(content.title()).isEqualTo("Welcome to Fanpay");
    assertThat(content.body()).contains("Hi Ava Okafor");
    assertThat(content.body()).contains("Welcome to Fanpay");
  }

  @Test
  void rendersDepositCompletedEmail() {
    var content = renderer.render(
      NotificationTemplateKey.DEPOSIT_COMPLETED_EMAIL,
      TestFixtures.depositCompletedPlan().payload());

    assertThat(content.title()).isEqualTo("Deposit Completed");
    assertThat(content.body()).contains("Your deposit has been completed");
    assertThat(content.body()).contains("250");
    assertThat(content.body()).contains("USD");
  }

  @Test
  void rendersDepositFailedEmail() {
    var content = renderer.render(
      NotificationTemplateKey.DEPOSIT_FAILED_EMAIL,
      TestFixtures.depositFailedPlan().payload());

    assertThat(content.title()).isEqualTo("Deposit Failed");
    assertThat(content.body()).contains("Your deposit could not be completed");
    assertThat(content.body()).contains(TestFixtures.FAILURE_REASON);
  }

  @Test
  void rendersTransferFailedEmail() {
    var content = renderer.render(
      NotificationTemplateKey.TRANSFER_FAILED_EMAIL,
      TestFixtures.transferFailedPlan().payload());

    assertThat(content.title()).isEqualTo("Transfer Failed");
    assertThat(content.body()).contains("Your transfer could not be completed");
    assertThat(content.body()).contains(TestFixtures.FAILURE_REASON);
  }
}
