package com.fanpay.notification.inapp;

import java.time.Instant;
import java.util.UUID;

public record InAppNotificationDto(
  UUID id,
  UUID userId,
  String eventType,
  String title,
  String body,
  String deepLink,
  Instant createdAt,
  Instant readAt
) {
}
