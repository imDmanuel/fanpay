package com.fanpay.notification.inapp;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.content.NotificationTemplateKey;
import com.fanpay.notification.content.PayloadDeserializer;
import org.junit.jupiter.api.Test;

class DefaultInAppNotificationContentRendererTest {

  private final DefaultInAppNotificationContentRenderer renderer =
    new DefaultInAppNotificationContentRenderer(new PayloadDeserializer(JsonMapper.builder()
      .enable(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN)
      .build()));

  @Test
  void rendersCustomInAppWelcomeMessage() {
    var content = renderer.render(
      NotificationTemplateKey.WELCOME_EMAIL,
      TestFixtures.welcomeEmailPlan().payload());

    assertThat(content.title()).isEqualTo("Welcome to Fanpay");
    assertThat(content.body()).isEqualTo("Your account is ready. Explore your dashboard to get started.");
    assertThat(content.body()).doesNotContain("Hi Ava Okafor");
  }

  @Test
  void rendersCustomInAppDepositCompletedMessage() {
    var content = renderer.render(
      NotificationTemplateKey.DEPOSIT_COMPLETED_EMAIL,
      TestFixtures.depositCompletedPlan().payload());

    assertThat(content.title()).isEqualTo("Deposit Completed");
    assertThat(content.body()).contains("USD was added to your wallet.");
    assertThat(content.body()).contains("250");
  }
}
