package com.fanpay.notification.content;

import java.util.Map;

public record NotificationContent(
  String recipientEmail,
  String title,
  String body,
  String deepLink,
  Map<String, Object> metadata
) {
  public NotificationContent(String recipientEmail, String title, String body, String deepLink) {
    this(recipientEmail, title, body, deepLink, Map.of());
  }
}
