package com.fanpay.notification.inapp;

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
public class DefaultInAppNotificationContentRenderer implements InAppNotificationContentRenderer {

  private final PayloadDeserializer payloadDeserializer;

  @Override
  public NotificationContent render(NotificationTemplateKey templateKey, JsonNode payload) {
    return switch (templateKey) {
      case WELCOME_EMAIL -> welcomeInApp(payloadDeserializer.toValue(payload, UserRegisteredEvent.class));
      case DEPOSIT_COMPLETED_EMAIL -> depositCompletedInApp(payloadDeserializer.toValue(payload, DepositCompletedEvent.class));
      case DEPOSIT_FAILED_EMAIL -> depositFailedInApp(payloadDeserializer.toValue(payload, DepositFailedEvent.class));
      case TRANSFER_SENT_EMAIL -> transferSentInApp(payloadDeserializer.toValue(payload, TransferCompletedEvent.class));
      case TRANSFER_RECEIVED_EMAIL -> transferReceivedInApp(payloadDeserializer.toValue(payload, TransferCompletedEvent.class));
      case TRANSFER_FAILED_EMAIL -> transferFailedInApp(payloadDeserializer.toValue(payload, TransferFailedEvent.class));
    };
  }

  private NotificationContent welcomeInApp(UserRegisteredEvent event) {
    return new NotificationContent(
      event.email(),
      "Welcome to Fanpay",
      "Your account is ready. Explore your dashboard to get started.",
      "/dashboard"
    );
  }

  private NotificationContent depositCompletedInApp(DepositCompletedEvent event) {
    return new NotificationContent(
      event.email(),
      "Deposit Completed",
      "%s %s was added to your wallet."
        .formatted(event.amount().toPlainString(), event.currency().getCurrencyCode()),
      "/transactions/" + event.transactionId()
    );
  }

  private NotificationContent depositFailedInApp(DepositFailedEvent event) {
    return new NotificationContent(
      event.email(),
      "Deposit Failed",
      "%s %s deposit failed: %s"
        .formatted(
          event.amount().toPlainString(),
          event.currency().getCurrencyCode(),
          event.failureReason()),
      "/transactions/" + event.transactionId()
    );
  }

  private NotificationContent transferSentInApp(TransferCompletedEvent event) {
    return new NotificationContent(
      event.senderEmail(),
      "Transfer Sent",
      "You sent %s %s to %s."
        .formatted(
          event.amount().toPlainString(),
          event.currency().getCurrencyCode(),
          event.receiverFullName()),
      "/transfers/" + event.transferId()
    );
  }

  private NotificationContent transferReceivedInApp(TransferCompletedEvent event) {
    return new NotificationContent(
      event.receiverEmail(),
      "Transfer Received",
      "You received %s %s from %s."
        .formatted(
          event.amount().toPlainString(),
          event.currency().getCurrencyCode(),
          event.senderFullName()),
      "/transfers/" + event.transferId()
    );
  }

  private NotificationContent transferFailedInApp(TransferFailedEvent event) {
    return new NotificationContent(
      event.senderEmail(),
      "Transfer Failed",
      "%s %s transfer failed: %s"
        .formatted(
          event.amount().toPlainString(),
          event.currency().getCurrencyCode(),
          event.failureReason()),
      "/transfers/" + event.transferId()
    );
  }
}
