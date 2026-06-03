package com.fanpay.notification.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.email.EmailTemplateKey;
import com.fanpay.notification.email.TransferReceivedEmailTemplateData;
import com.fanpay.notification.email.TransferSentEmailTemplateData;
import org.junit.jupiter.api.Test;

class TransferCompletedNotificationEventHandlerTest {

  private final TransferCompletedNotificationEventHandler handler =
    new TransferCompletedNotificationEventHandler(objectMapper());

  private static ObjectMapper objectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.configure(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN, true);
    return mapper;
  }

  @Test
  void createsSentAndReceivedEmailPlans() {
    var plans = handler.plan(TestFixtures.transferCompletedEvent());

    assertThat(plans).hasSize(2);

    NotificationPlan sent = plans.get(0);
    assertThat(sent.userId()).isEqualTo(TestFixtures.USER_ID);
    assertThat(sent.eventType()).isEqualTo("TransferCompleted");
    assertThat(sent.referenceId()).isEqualTo(TestFixtures.TRANSFER_ID + ":sent");
    assertThat(sent.templateKey()).isEqualTo(EmailTemplateKey.TRANSFER_SENT_EMAIL);
    assertThat(sent.templateData()).isInstanceOf(TransferSentEmailTemplateData.class);

    TransferSentEmailTemplateData sentData = (TransferSentEmailTemplateData) sent.templateData();
    assertThat(sentData.counterpartyName()).isEqualTo(TestFixtures.RECEIVER_FULL_NAME);

    NotificationPlan received = plans.get(1);
    assertThat(received.userId()).isEqualTo(TestFixtures.RECEIVER_USER_ID);
    assertThat(received.referenceId()).isEqualTo(TestFixtures.TRANSFER_ID + ":received");
    assertThat(received.templateKey()).isEqualTo(EmailTemplateKey.TRANSFER_RECEIVED_EMAIL);
    assertThat(received.templateData()).isInstanceOf(TransferReceivedEmailTemplateData.class);

    TransferReceivedEmailTemplateData receivedData = (TransferReceivedEmailTemplateData) received.templateData();
    assertThat(receivedData.counterpartyName()).isEqualTo(TestFixtures.FULL_NAME);
    assertThat(received.channel()).isEqualTo(NotificationChannel.EMAIL);
  }
}
