package com.fanpay.notification.event;

import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.email.EmailTemplateKey;

public record NotificationPlan(
  UUID userId,
  NotificationChannel channel,
  String eventType,
  String referenceId,
  EmailTemplateKey templateKey,
  JsonNode payload,
  NotificationTemplateData templateData
) {
}
