package com.fanpay.notification.email;

import com.fanpay.notification.event.NotificationPlan;

public interface EmailTemplateRenderer {

  EmailMessage render(NotificationPlan plan);
}
