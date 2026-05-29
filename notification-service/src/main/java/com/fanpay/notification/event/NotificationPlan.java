package com.fanpay.notification.event;

import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.core.NotificationChannel;

public record NotificationPlan(
  UUID userId,
  NotificationChannel channel,
  String eventType,
  String referenceId,
  String templateKey,
  JsonNode payload,
  Map<String, Object> templateVariables
) {
}
