package com.fanpay.notification.email;

import java.util.Map;

import com.fanpay.notification.event.NotificationPlan;
import org.springframework.stereotype.Component;

@Component
public class DefaultEmailTemplateRenderer implements EmailTemplateRenderer {

  @Override
  public EmailMessage render(NotificationPlan plan) {
    return switch (plan.templateKey()) {
      case "WELCOME_EMAIL" -> welcomeEmail(plan.templateVariables());
      default -> throw new IllegalArgumentException("Unknown email template: " + plan.templateKey());
    };
  }

  private EmailMessage welcomeEmail(Map<String, Object> variables) {
    String to = String.valueOf(variables.get("email"));
    String fullName = String.valueOf(variables.get("fullName"));

    return new EmailMessage(
      to,
      "Welcome to Fanpay",
      """
        Hi %s,

        Welcome to Fanpay. Your account has been created successfully.

        We're happy to have you with us.
        """.formatted(fullName)
    );
  }
}
