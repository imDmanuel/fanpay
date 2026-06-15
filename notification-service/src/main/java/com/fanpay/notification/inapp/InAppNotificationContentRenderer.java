package com.fanpay.notification.inapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.content.NotificationTemplateKey;

public interface InAppNotificationContentRenderer {

  NotificationContent render(NotificationTemplateKey templateKey, JsonNode payload);
}
