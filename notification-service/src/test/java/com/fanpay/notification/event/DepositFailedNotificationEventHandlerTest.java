package com.fanpay.notification.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.events.FanpayEventType;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.email.DepositFailedEmailTemplateData;
import com.fanpay.notification.email.EmailTemplateKey;
import org.junit.jupiter.api.Test;

class DepositFailedNotificationEventHandlerTest {

  private final DepositFailedNotificationEventHandler handler =
    new DepositFailedNotificationEventHandler(objectMapper());

  private static ObjectMapper objectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.configure(JsonGenerator.Feature.WRITE_BIGDECIMAL_AS_PLAIN, true);
    return mapper;
  }

  @Test
  void createsDepositFailedEmailPlan() {
    NotificationPlan plan = handler.plan(TestFixtures.depositFailedEvent()).get(0);

    assertThat(plan.userId()).isEqualTo(TestFixtures.USER_ID);
    assertThat(plan.channel()).isEqualTo(NotificationChannel.EMAIL);
    assertThat(plan.eventType()).isEqualTo(FanpayEventType.DEPOSIT_FAILED.eventType());
    assertThat(plan.referenceId()).isEqualTo(TestFixtures.TRANSACTION_ID.toString());
    assertThat(plan.templateKey()).isEqualTo(EmailTemplateKey.DEPOSIT_FAILED_EMAIL);
    assertThat(plan.templateData()).isInstanceOf(DepositFailedEmailTemplateData.class);

    DepositFailedEmailTemplateData data = (DepositFailedEmailTemplateData) plan.templateData();
    assertThat(data.failureReason()).isEqualTo(TestFixtures.FAILURE_REASON);
    assertThat(plan.payload().get("amount").decimalValue())
      .isEqualByComparingTo(TestFixtures.TRANSACTION_AMOUNT);
  }
}
