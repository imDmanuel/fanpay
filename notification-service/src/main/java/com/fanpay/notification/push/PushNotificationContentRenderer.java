package com.fanpay.notification.push;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.content.NotificationContent;
import com.fanpay.notification.content.NotificationTemplateKey;

public interface PushNotificationContentRenderer {

  NotificationContent render(NotificationTemplateKey templateKey, JsonNode payload);
}
