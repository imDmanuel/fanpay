package com.fanpay.notification.push;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.content.NotificationTemplateKey;
import com.fanpay.notification.content.PayloadDeserializer;
import com.fanpay.notification.dto.DepositCompletedEvent;
import com.fanpay.notification.dto.DepositFailedEvent;
import com.fanpay.notification.dto.TransferCompletedEvent;
import com.fanpay.notification.dto.TransferFailedEvent;
import com.fanpay.notification.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DefaultPushNotificationContentRenderer implements PushNotificationContentRenderer {

  private final PayloadDeserializer payloadDeserializer;

  @Override
  public NotificationContent render(NotificationTemplateKey templateKey, JsonNode payload) {
    return switch (templateKey) {
      case WELCOME_EMAIL -> welcomePush(payloadDeserializer.toValue(payload, UserRegisteredEvent.class));
      case DEPOSIT_COMPLETED_EMAIL -> depositCompletedPush(payloadDeserializer.toValue(payload, DepositCompletedEvent.class));
      case DEPOSIT_FAILED_EMAIL -> depositFailedPush(payloadDeserializer.toValue(payload, DepositFailedEvent.class));
      case TRANSFER_SENT_EMAIL -> transferSentPush(payloadDeserializer.toValue(payload, TransferCompletedEvent.class));
      case TRANSFER_RECEIVED_EMAIL -> transferReceivedPush(payloadDeserializer.toValue(payload, TransferCompletedEvent.class));
      case TRANSFER_FAILED_EMAIL -> transferFailedPush(payloadDeserializer.toValue(payload, TransferFailedEvent.class));
    };
  }

  private NotificationContent welcomePush(UserRegisteredEvent event) {
    return new NotificationContent(
      event.email(),
      "Welcome to Fanpay",
      "Your Fanpay account is ready.",
      "/dashboard"
    );
  }

  private NotificationContent depositCompletedPush(DepositCompletedEvent event) {
    return new NotificationContent(
      event.email(),
      "Deposit Completed",
      "%s %s deposited successfully."
        .formatted(event.amount().toPlainString(), event.currency().getCurrencyCode()),
      "/transactions/" + event.transactionId()
    );
  }

  private NotificationContent depositFailedPush(DepositFailedEvent event) {
    return new NotificationContent(
      event.email(),
      "Deposit Failed",
      "Your %s %s deposit could not be completed."
        .formatted(event.amount().toPlainString(), event.currency().getCurrencyCode()),
      "/transactions/" + event.transactionId()
    );
  }

  private NotificationContent transferSentPush(TransferCompletedEvent event) {
    return new NotificationContent(
      event.senderEmail(),
      "Transfer Sent",
      "%s %s sent to %s."
        .formatted(
          event.amount().toPlainString(),
          event.currency().getCurrencyCode(),
          event.receiverFullName()),
      "/transfers/" + event.transferId()
    );
  }

  private NotificationContent transferReceivedPush(TransferCompletedEvent event) {
    return new NotificationContent(
      event.receiverEmail(),
      "Money Received",
      "%s %s from %s."
        .formatted(
          event.amount().toPlainString(),
          event.currency().getCurrencyCode(),
          event.senderFullName()),
      "/transfers/" + event.transferId()
    );
  }

  private NotificationContent transferFailedPush(TransferFailedEvent event) {
    return new NotificationContent(
      event.senderEmail(),
      "Transfer Failed",
      "Your %s %s transfer could not be completed."
        .formatted(event.amount().toPlainString(), event.currency().getCurrencyCode()),
      "/transfers/" + event.transferId()
    );
  }
}
