package com.fanpay.notification.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.email.DepositCompletedEmailTemplateData;
import com.fanpay.notification.email.EmailTemplateKey;
import org.junit.jupiter.api.Test;

class DepositCompletedNotificationEventHandlerTest {

  private final DepositCompletedNotificationEventHandler handler =
    new DepositCompletedNotificationEventHandler(objectMapper());

  private static ObjectMapper objectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.configure(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN, true);
    return mapper;
  }

  @Test
  void createsDepositCompletedEmailPlan() {
    NotificationPlan plan = handler.plan(TestFixtures.depositCompletedEvent()).get(0);

    assertThat(plan.userId()).isEqualTo(TestFixtures.USER_ID);
    assertThat(plan.channel()).isEqualTo(NotificationChannel.EMAIL);
    assertThat(plan.eventType()).isEqualTo("DepositCompleted");
    assertThat(plan.referenceId()).isEqualTo(TestFixtures.TRANSACTION_ID.toString());
    assertThat(plan.templateKey()).isEqualTo(EmailTemplateKey.DEPOSIT_COMPLETED_EMAIL);
    assertThat(plan.templateData()).isInstanceOf(DepositCompletedEmailTemplateData.class);

    DepositCompletedEmailTemplateData data = (DepositCompletedEmailTemplateData) plan.templateData();
    assertThat(data.email()).isEqualTo(TestFixtures.EMAIL);
    assertThat(data.amount()).isEqualByComparingTo(TestFixtures.TRANSACTION_AMOUNT);

    assertThat(plan.payload().get("amount").decimalValue())
      .isEqualByComparingTo(TestFixtures.TRANSACTION_AMOUNT);
  }
}
