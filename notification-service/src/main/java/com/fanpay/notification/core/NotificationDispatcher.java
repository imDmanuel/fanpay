package com.fanpay.notification.core;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.fanpay.notification.event.NotificationPlan;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificationDispatcher {

  private final Map<NotificationChannel, NotificationChannelHandler> handlers;

  public NotificationDispatcher(List<NotificationChannelHandler> handlers) {
    this.handlers = new EnumMap<>(NotificationChannel.class);
    for (NotificationChannelHandler handler : handlers) {
      this.handlers.put(handler.channel(), handler);
    }
  }

  public void dispatch(Notification notification, NotificationPlan plan) {
    NotificationChannelHandler handler = handlers.get(notification.getChannel());
    if (handler == null) {
      throw new IllegalStateException("No handler registered for channel " + notification.getChannel());
    }

    log.info("Dispatching notificationId={} to channel={}", notification.getId(), notification.getChannel());
    handler.send(notification, plan);
  }
}
