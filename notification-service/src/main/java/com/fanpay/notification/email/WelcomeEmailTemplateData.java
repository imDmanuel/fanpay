package com.fanpay.notification.email;

public record WelcomeEmailTemplateData(
  String email,
  String fullName
) implements EmailTemplateData {
}
