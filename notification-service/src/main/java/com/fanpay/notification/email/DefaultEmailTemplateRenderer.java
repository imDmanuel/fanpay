package com.fanpay.notification.email;

import com.fanpay.notification.event.NotificationPlan;
import org.springframework.stereotype.Component;

@Component
public class DefaultEmailTemplateRenderer implements EmailTemplateRenderer {

  @Override
  public EmailMessage render(NotificationPlan plan) {
    return switch (plan.templateKey()) {
      case WELCOME_EMAIL -> welcomeEmail(requireTemplateData(plan, WelcomeEmailTemplateData.class));
      case DEPOSIT_COMPLETED_EMAIL -> depositCompletedEmail(requireTemplateData(plan, DepositCompletedEmailTemplateData.class));
      case DEPOSIT_FAILED_EMAIL -> depositFailedEmail(requireTemplateData(plan, DepositFailedEmailTemplateData.class));
      case TRANSFER_SENT_EMAIL -> transferSentEmail(requireTemplateData(plan, TransferSentEmailTemplateData.class));
      case TRANSFER_RECEIVED_EMAIL -> transferReceivedEmail(requireTemplateData(plan, TransferReceivedEmailTemplateData.class));
      case TRANSFER_FAILED_EMAIL -> transferFailedEmail(requireTemplateData(plan, TransferFailedEmailTemplateData.class));
    };
  }

  private EmailMessage welcomeEmail(WelcomeEmailTemplateData variables) {
    return new EmailMessage(
      variables.email(),
      "Welcome to Fanpay",
      """
        Hi %s,

        Welcome to Fanpay. Your account has been created successfully.

        We're happy to have you with us.
        """.formatted(variables.fullName()));
  }

  private EmailMessage depositCompletedEmail(DepositCompletedEmailTemplateData variables) {
    return new EmailMessage(
      variables.email(),
      "Deposit Completed",
      """
        Hi %s,

        Your deposit has been completed successfully.

        Amount: %s %s
        Transaction ID: %s
        """.formatted(
        variables.fullName(),
        variables.amount(),
        variables.currency(),
        variables.transactionId()));
  }

  private EmailMessage transferSentEmail(TransferSentEmailTemplateData variables) {
    return new EmailMessage(
      variables.email(),
      "Transfer Sent",
      """
        Hi %s,

        You sent %s %s to %s.

        Transfer ID: %s
        """.formatted(
        variables.fullName(),
        variables.amount(),
        variables.currency(),
        variables.counterpartyName(),
        variables.transferId()));
  }

  private EmailMessage depositFailedEmail(DepositFailedEmailTemplateData variables) {
    return new EmailMessage(
      variables.email(),
      "Deposit Failed",
      """
        Hi %s,

        Your deposit could not be completed.

        Amount: %s %s
        Transaction ID: %s
        Reason: %s
        """.formatted(
        variables.fullName(),
        variables.amount(),
        variables.currency(),
        variables.transactionId(),
        variables.failureReason()));
  }

  private EmailMessage transferFailedEmail(TransferFailedEmailTemplateData variables) {
    return new EmailMessage(
      variables.email(),
      "Transfer Failed",
      """
        Hi %s,

        Your transfer could not be completed.

        Amount: %s %s
        Transfer ID: %s
        Reason: %s
        """.formatted(
        variables.fullName(),
        variables.amount(),
        variables.currency(),
        variables.transferId(),
        variables.failureReason()));
  }

  private EmailMessage transferReceivedEmail(TransferReceivedEmailTemplateData variables) {
    return new EmailMessage(
      variables.email(),
      "Transfer Received",
      """
        Hi %s,

        You received %s %s from %s.

        Transfer ID: %s
        """.formatted(
        variables.fullName(),
        variables.amount(),
        variables.currency(),
        variables.counterpartyName(),
        variables.transferId()));
  }

  private <T> T requireTemplateData(NotificationPlan plan, Class<T> type) {
    if (!type.isInstance(plan.templateData())) {
      throw new IllegalArgumentException("Template " + plan.templateKey() + " requires " + type.getSimpleName());
    }
    return type.cast(plan.templateData());
  }
}
