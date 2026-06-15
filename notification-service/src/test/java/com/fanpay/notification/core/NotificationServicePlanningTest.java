package com.fanpay.notification.core;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.events.FanpayEventType;
import com.fanpay.events.TransferReferenceIds;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.content.NotificationTemplateKey;
import com.fanpay.notification.event.NotificationPlan;
import com.fanpay.notification.planning.ExpiryRules;

class NotificationServicePlanningTest {

  private final NotificationService notificationService = new NotificationService(
    null,
    null,
    null,
    new ObjectMapper(),
    new ExpiryRules()
  );

  @Test
  void plansWelcomeEmailAndInApp() {
    var plans = invokePlansForUserRegistered();

    assertThat(plans).hasSize(2);
    assertThat(plans).extracting(NotificationPlan::channel)
      .containsExactly(NotificationChannel.EMAIL, NotificationChannel.IN_APP);

    NotificationPlan emailPlan = plans.get(0);
    assertThat(emailPlan.userId()).isEqualTo(TestFixtures.USER_ID);
    assertThat(emailPlan.channel()).isEqualTo(NotificationChannel.EMAIL);
    assertThat(emailPlan.eventType()).isEqualTo(FanpayEventType.USER_REGISTERED.eventType());
    assertThat(emailPlan.referenceId()).isEqualTo(TestFixtures.USER_ID.toString());
    assertThat(emailPlan.templateKey()).isEqualTo(NotificationTemplateKey.WELCOME_EMAIL);
    assertThat(emailPlan.payload().get("email").asText()).isEqualTo(TestFixtures.EMAIL);
  }

  @Test
  void plansTransferCompletedFanOut() {
    var plans = invokePlansForTransferCompleted();

    assertThat(plans).hasSize(6);
    assertThat(plans.get(0).referenceId()).isEqualTo(TransferReferenceIds.sent(TestFixtures.TRANSFER_ID));
    assertThat(plans.get(0).templateKey()).isEqualTo(NotificationTemplateKey.TRANSFER_SENT_EMAIL);
    assertThat(plans.get(3).referenceId()).isEqualTo(TransferReferenceIds.received(TestFixtures.TRANSFER_ID));
    assertThat(plans.get(3).templateKey()).isEqualTo(NotificationTemplateKey.TRANSFER_RECEIVED_EMAIL);
  }

  private java.util.List<NotificationPlan> invokePlansForUserRegistered() {
  return org.springframework.test.util.ReflectionTestUtils.invokeMethod(
      notificationService,
      "forUser",
      TestFixtures.USER_ID,
      FanpayEventType.USER_REGISTERED.eventType(),
      TestFixtures.USER_ID.toString(),
      NotificationTemplateKey.WELCOME_EMAIL,
      new ObjectMapper().valueToTree(TestFixtures.userRegisteredEvent()),
      new NotificationChannel[] { NotificationChannel.EMAIL, NotificationChannel.IN_APP }
    );
  }

  private java.util.List<NotificationPlan> invokePlansForTransferCompleted() {
    var event = TestFixtures.transferCompletedEvent();
    var payload = new ObjectMapper().valueToTree(event);
    String eventType = FanpayEventType.TRANSFER_COMPLETED.eventType();

    var senderPlans = org.springframework.test.util.ReflectionTestUtils.<java.util.List<NotificationPlan>>invokeMethod(
      notificationService,
      "forUser",
      event.senderUserId(),
      eventType,
      TransferReferenceIds.sent(event.transferId()),
      NotificationTemplateKey.TRANSFER_SENT_EMAIL,
      payload,
      new NotificationChannel[] {
        NotificationChannel.EMAIL, NotificationChannel.IN_APP, NotificationChannel.PUSH
      }
    );
    var receiverPlans = org.springframework.test.util.ReflectionTestUtils.<java.util.List<NotificationPlan>>invokeMethod(
      notificationService,
      "forUser",
      event.receiverUserId(),
      eventType,
      TransferReferenceIds.received(event.transferId()),
      NotificationTemplateKey.TRANSFER_RECEIVED_EMAIL,
      payload,
      new NotificationChannel[] {
        NotificationChannel.EMAIL, NotificationChannel.IN_APP, NotificationChannel.PUSH
      }
    );

    var all = new java.util.ArrayList<NotificationPlan>();
    all.addAll(senderPlans);
    all.addAll(receiverPlans);
    return all;
  }
}
