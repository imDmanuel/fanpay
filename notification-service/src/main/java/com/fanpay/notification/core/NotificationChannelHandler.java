package com.fanpay.notification.core;

import com.fanpay.notification.event.NotificationPlan;

public interface NotificationChannelHandler {

  NotificationChannel channel();

  void send(Notification notification, NotificationPlan plan);
}
