package com.fanpay.notification.email;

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
public class DefaultEmailNotificationContentRenderer implements EmailNotificationContentRenderer {

  private final PayloadDeserializer payloadDeserializer;

  @Override
  public NotificationContent render(NotificationTemplateKey templateKey, JsonNode payload) {
    return switch (templateKey) {
      case WELCOME_EMAIL -> welcomeEmail(payloadDeserializer.toValue(payload, UserRegisteredEvent.class));
      case DEPOSIT_COMPLETED_EMAIL -> depositCompletedEmail(payloadDeserializer.toValue(payload, DepositCompletedEvent.class));
      case DEPOSIT_FAILED_EMAIL -> depositFailedEmail(payloadDeserializer.toValue(payload, DepositFailedEvent.class));
      case TRANSFER_SENT_EMAIL -> transferSentEmail(payloadDeserializer.toValue(payload, TransferCompletedEvent.class));
      case TRANSFER_RECEIVED_EMAIL -> transferReceivedEmail(payloadDeserializer.toValue(payload, TransferCompletedEvent.class));
      case TRANSFER_FAILED_EMAIL -> transferFailedEmail(payloadDeserializer.toValue(payload, TransferFailedEvent.class));
    };
  }

  private NotificationContent welcomeEmail(UserRegisteredEvent event) {
    return new NotificationContent(
      event.email(),
      "Welcome to Fanpay",
      """
        Hi %s,

        Welcome to Fanpay. Your account has been created successfully.

        We're happy to have you with us.
        """.formatted(event.fullName()),
      "/dashboard"
    );
  }

  private NotificationContent depositCompletedEmail(DepositCompletedEvent event) {
    return new NotificationContent(
      event.email(),
      "Deposit Completed",
      """
        Hi %s,

        Your deposit has been completed successfully.

        Amount: %s %s
        Transaction ID: %s
        """.formatted(
        event.fullName(),
        event.amount().toPlainString(),
        event.currency().getCurrencyCode(),
        event.transactionId()),
      "/transactions/" + event.transactionId()
    );
  }

  private NotificationContent depositFailedEmail(DepositFailedEvent event) {
    return new NotificationContent(
      event.email(),
      "Deposit Failed",
      """
        Hi %s,

        Your deposit could not be completed.

        Amount: %s %s
        Transaction ID: %s
        Reason: %s
        """.formatted(
        event.fullName(),
        event.amount().toPlainString(),
        event.currency().getCurrencyCode(),
        event.transactionId(),
        event.failureReason()),
      "/transactions/" + event.transactionId()
    );
  }

  private NotificationContent transferSentEmail(TransferCompletedEvent event) {
    return new NotificationContent(
      event.senderEmail(),
      "Transfer Sent",
      """
        Hi %s,

        You sent %s %s to %s.

        Transfer ID: %s
        """.formatted(
        event.senderFullName(),
        event.amount().toPlainString(),
        event.currency().getCurrencyCode(),
        event.receiverFullName(),
        event.transferId()),
      "/transfers/" + event.transferId()
    );
  }

  private NotificationContent transferReceivedEmail(TransferCompletedEvent event) {
    return new NotificationContent(
      event.receiverEmail(),
      "Transfer Received",
      """
        Hi %s,

        You received %s %s from %s.

        Transfer ID: %s
        """.formatted(
        event.receiverFullName(),
        event.amount().toPlainString(),
        event.currency().getCurrencyCode(),
        event.senderFullName(),
        event.transferId()),
      "/transfers/" + event.transferId()
    );
  }

  private NotificationContent transferFailedEmail(TransferFailedEvent event) {
    return new NotificationContent(
      event.senderEmail(),
      "Transfer Failed",
      """
        Hi %s,

        Your transfer could not be completed.

        Amount: %s %s
        Transfer ID: %s
        Reason: %s
        """.formatted(
        event.senderFullName(),
        event.amount().toPlainString(),
        event.currency().getCurrencyCode(),
        event.transferId(),
        event.failureReason()),
      "/transfers/" + event.transferId()
    );
  }
}
