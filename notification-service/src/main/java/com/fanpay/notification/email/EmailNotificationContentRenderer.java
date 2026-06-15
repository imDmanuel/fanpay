package com.fanpay.notification.email;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.content.NotificationTemplateKey;

public interface EmailNotificationContentRenderer {

  NotificationContent render(NotificationTemplateKey templateKey, JsonNode payload);
}
