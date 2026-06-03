package com.fanpay.notification.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.events.FanpayEventType;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.email.EmailTemplateKey;
import com.fanpay.notification.email.TransferFailedEmailTemplateData;
import org.junit.jupiter.api.Test;

class TransferFailedNotificationEventHandlerTest {

  private final TransferFailedNotificationEventHandler handler =
    new TransferFailedNotificationEventHandler(objectMapper());

  private static ObjectMapper objectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.configure(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN, true);
    return mapper;
  }

  @Test
  void createsSingleSenderEmailPlan() {
    var plans = handler.plan(TestFixtures.transferFailedEvent());

    assertThat(plans).hasSize(1);

    NotificationPlan plan = plans.get(0);
    assertThat(plan.userId()).isEqualTo(TestFixtures.USER_ID);
    assertThat(plan.channel()).isEqualTo(NotificationChannel.EMAIL);
    assertThat(plan.eventType()).isEqualTo(FanpayEventType.TRANSFER_FAILED.eventType());
    assertThat(plan.referenceId()).isEqualTo(TestFixtures.TRANSFER_ID.toString());
    assertThat(plan.templateKey()).isEqualTo(EmailTemplateKey.TRANSFER_FAILED_EMAIL);
    assertThat(plan.templateData()).isInstanceOf(TransferFailedEmailTemplateData.class);

    TransferFailedEmailTemplateData data = (TransferFailedEmailTemplateData) plan.templateData();
    assertThat(data.failureReason()).isEqualTo(TestFixtures.FAILURE_REASON);
  }
}
