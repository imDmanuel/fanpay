package com.fanpay.notification;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.core.Notification;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.core.NotificationStatus;
import com.fanpay.events.FanpayEventType;
import com.fanpay.notification.dto.DepositCompletedEvent;
import com.fanpay.notification.dto.DepositFailedEvent;
import com.fanpay.notification.dto.TransferCompletedEvent;
import com.fanpay.notification.dto.TransferFailedEvent;
import com.fanpay.notification.dto.UserRegisteredEvent;
import com.fanpay.notification.email.DepositCompletedEmailTemplateData;
import com.fanpay.notification.email.DepositFailedEmailTemplateData;
import com.fanpay.notification.email.EmailTemplateKey;
import com.fanpay.notification.email.TransferFailedEmailTemplateData;
import com.fanpay.notification.email.TransferReceivedEmailTemplateData;
import com.fanpay.notification.email.TransferSentEmailTemplateData;
import com.fanpay.notification.email.WelcomeEmailTemplateData;
import com.fanpay.notification.event.NotificationPlan;

public final class TestFixtures {

  public static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
  public static final UUID RECEIVER_USER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
  public static final String EMAIL = "ava@example.com";
  public static final String FULL_NAME = "Ava Okafor";
  public static final String RECEIVER_EMAIL = "bob@example.com";
  public static final String RECEIVER_FULL_NAME = "Bob Smith";
  public static final String EVENT_TYPE = "UserRegistered";
  public static final String REFERENCE_ID = USER_ID.toString();
  public static final UUID TRANSACTION_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
  public static final UUID TRANSFER_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
  public static final BigDecimal TRANSACTION_AMOUNT = new BigDecimal("250.00");
  public static final String CURRENCY_CODE = "USD";
  public static final String FAILURE_REASON = "Insufficient balance";

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  private TestFixtures() {
  }

  public static UserRegisteredEvent userRegisteredEvent() {
    return new UserRegisteredEvent(USER_ID, EMAIL, FULL_NAME);
  }

  public static DepositCompletedEvent depositCompletedEvent() {
    return new DepositCompletedEvent(
      TRANSACTION_ID,
      USER_ID,
      EMAIL,
      FULL_NAME,
      Currency.getInstance(CURRENCY_CODE),
      TRANSACTION_AMOUNT
    );
  }

  public static DepositFailedEvent depositFailedEvent() {
    return new DepositFailedEvent(
      TRANSACTION_ID,
      USER_ID,
      EMAIL,
      FULL_NAME,
      Currency.getInstance(CURRENCY_CODE),
      TRANSACTION_AMOUNT,
      FAILURE_REASON
    );
  }

  public static TransferFailedEvent transferFailedEvent() {
    return new TransferFailedEvent(
      TRANSFER_ID,
      TRANSACTION_AMOUNT,
      Currency.getInstance(CURRENCY_CODE),
      USER_ID,
      EMAIL,
      FULL_NAME,
      FAILURE_REASON
    );
  }

  public static TransferCompletedEvent transferCompletedEvent() {
    return new TransferCompletedEvent(
      TRANSFER_ID,
      TRANSACTION_AMOUNT,
      Currency.getInstance(CURRENCY_CODE),
      USER_ID,
      EMAIL,
      FULL_NAME,
      RECEIVER_USER_ID,
      RECEIVER_EMAIL,
      RECEIVER_FULL_NAME
    );
  }

  public static NotificationPlan welcomeEmailPlan() {
    return new NotificationPlan(
      USER_ID,
      NotificationChannel.EMAIL,
      FanpayEventType.USER_REGISTERED.eventType(),
      REFERENCE_ID,
      EmailTemplateKey.WELCOME_EMAIL,
      OBJECT_MAPPER.valueToTree(userRegisteredEvent()),
      new WelcomeEmailTemplateData(EMAIL, FULL_NAME)
    );
  }

  public static NotificationPlan depositCompletedPlan() {
    return new NotificationPlan(
      USER_ID,
      NotificationChannel.EMAIL,
      FanpayEventType.DEPOSIT_COMPLETED.eventType(),
      TRANSACTION_ID.toString(),
      EmailTemplateKey.DEPOSIT_COMPLETED_EMAIL,
      OBJECT_MAPPER.valueToTree(depositCompletedEvent()),
      new DepositCompletedEmailTemplateData(
        EMAIL,
        FULL_NAME,
        TRANSACTION_AMOUNT,
        CURRENCY_CODE,
        TRANSACTION_ID,
        USER_ID
      )
    );
  }

  public static NotificationPlan depositFailedPlan() {
    return new NotificationPlan(
      USER_ID,
      NotificationChannel.EMAIL,
      FanpayEventType.DEPOSIT_FAILED.eventType(),
      TRANSACTION_ID.toString(),
      EmailTemplateKey.DEPOSIT_FAILED_EMAIL,
      OBJECT_MAPPER.valueToTree(depositFailedEvent()),
      new DepositFailedEmailTemplateData(
        EMAIL,
        FULL_NAME,
        TRANSACTION_AMOUNT,
        CURRENCY_CODE,
        TRANSACTION_ID,
        USER_ID,
        FAILURE_REASON
      )
    );
  }

  public static NotificationPlan transferFailedPlan() {
    return new NotificationPlan(
      USER_ID,
      NotificationChannel.EMAIL,
      FanpayEventType.TRANSFER_FAILED.eventType(),
      TRANSFER_ID.toString(),
      EmailTemplateKey.TRANSFER_FAILED_EMAIL,
      OBJECT_MAPPER.valueToTree(transferFailedEvent()),
      new TransferFailedEmailTemplateData(
        EMAIL,
        FULL_NAME,
        TRANSACTION_AMOUNT,
        CURRENCY_CODE,
        TRANSFER_ID,
        USER_ID,
        FAILURE_REASON
      )
    );
  }

  public static Notification notification(NotificationChannel channel, NotificationStatus status) {
    return Notification.builder()
      .id(UUID.fromString("22222222-2222-2222-2222-222222222222"))
      .userId(USER_ID)
      .channel(channel)
      .status(status)
      .eventType(EVENT_TYPE)
      .referenceId(REFERENCE_ID)
      .payload(OBJECT_MAPPER.valueToTree(userRegisteredEvent()))
      .retryCount(0)
      .build();
  }

  public static Notification copy(Notification notification) {
    return Notification.builder()
      .id(notification.getId())
      .userId(notification.getUserId())
      .channel(notification.getChannel())
      .status(notification.getStatus())
      .eventType(notification.getEventType())
      .referenceId(notification.getReferenceId())
      .payload(notification.getPayload())
      .retryCount(notification.getRetryCount())
      .sentAt(notification.getSentAt())
      .build();
  }
}
