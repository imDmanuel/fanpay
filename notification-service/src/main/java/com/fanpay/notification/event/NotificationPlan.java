package com.fanpay.notification.event;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.content.NotificationTemplateKey;
import com.fanpay.notification.core.NotificationChannel;

public record NotificationPlan(
  UUID userId,
  NotificationChannel channel,
  String eventType,
  String referenceId,
  NotificationTemplateKey templateKey,
  JsonNode payload,
  Instant expiresAt
) {
  public NotificationPlan(
    UUID userId,
    NotificationChannel channel,
    String eventType,
    String referenceId,
    NotificationTemplateKey templateKey,
    JsonNode payload
  ) {
    this(userId, channel, eventType, referenceId, templateKey, payload, null);
  }
}
