package com.fanpay.notification.event;

import java.util.List;

public interface NotificationEventHandler<T> {

  Class<T> eventClass();

  List<NotificationPlan> plan(T event);
}
