package com.fanpay.notification.event;

import java.util.List;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class NotificationEventRouter {

  private final List<NotificationEventHandler<?>> handlers;

  public NotificationEventRouter(List<NotificationEventHandler<?>> handlers) {
    this.handlers = handlers;
  }

  public <T> List<NotificationPlan> route(T event) {
    NotificationEventHandler<T> handler = resolveHandler(event);
    log.info("Routing event {} using handler {}", event.getClass().getSimpleName(), handler.getClass().getSimpleName());
    return handler.plan(event);
  }

  @SuppressWarnings("unchecked")
  private <T> NotificationEventHandler<T> resolveHandler(T event) {
    return (NotificationEventHandler<T>) handlers.stream()
      .filter(handler -> handler.eventClass().isInstance(event))
      .findFirst()
      .orElseThrow(() -> new IllegalStateException(
        "No notification event handler registered for " + event.getClass().getName()));
  }
}
