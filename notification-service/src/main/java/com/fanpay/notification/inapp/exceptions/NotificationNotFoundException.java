package com.fanpay.notification.inapp.exceptions;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.fanpay.notification.common.exceptions.BusinessException;

public class NotificationNotFoundException extends BusinessException {

  private final UUID notificationId;

  public NotificationNotFoundException(UUID id) {
    super("Notification not found: " + id, HttpStatus.NOT_FOUND);
    this.notificationId = id;
  }

  public UUID getNotificationId() {
    return notificationId;
  }
}
