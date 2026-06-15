package com.fanpay.notification.push;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.content.NotificationTemplateKey;
import com.fanpay.notification.content.PayloadDeserializer;
import org.junit.jupiter.api.Test;

class DefaultPushNotificationContentRendererTest {

  private final DefaultPushNotificationContentRenderer renderer =
    new DefaultPushNotificationContentRenderer(new PayloadDeserializer(JsonMapper.builder()
      .enable(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN)
      .build()));

  @Test
  void rendersCustomPushWelcomeMessage() {
    var content = renderer.render(
      NotificationTemplateKey.WELCOME_EMAIL,
      TestFixtures.welcomeEmailPlan().payload());

    assertThat(content.title()).isEqualTo("Welcome to Fanpay");
    assertThat(content.body()).isEqualTo("Your Fanpay account is ready.");
  }

  @Test
  void rendersCustomPushTransferReceivedMessage() {
    var payload = JsonMapper.builder()
      .enable(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN)
      .build()
      .valueToTree(TestFixtures.transferCompletedEvent());

    var content = renderer.render(
      NotificationTemplateKey.TRANSFER_RECEIVED_EMAIL,
      payload);

    assertThat(content.title()).isEqualTo("Money Received");
    assertThat(content.body()).contains("USD from Ava Okafor.");
    assertThat(content.body()).contains("250");
  }
}
