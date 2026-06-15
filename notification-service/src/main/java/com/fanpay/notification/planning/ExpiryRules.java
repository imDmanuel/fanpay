package com.fanpay.notification.planning;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Component;

import com.fanpay.events.FanpayEventType;
import com.fanpay.notification.core.NotificationChannel;

@Component
public class ExpiryRules {

  public Instant forChannel(NotificationChannel channel, String eventType) {
    if (channel == NotificationChannel.IN_APP) {
      return null;
    }

    Instant now = Instant.now();
    return switch (channel) {
      case EMAIL -> now.plus(24, ChronoUnit.HOURS);
      case PUSH -> pushExpiry(eventType, now);
      default -> null;
    };
  }

  private Instant pushExpiry(String eventType, Instant now) {
    if (FanpayEventType.USER_REGISTERED.eventType().equals(eventType)) {
      return now.plus(15, ChronoUnit.MINUTES);
    }
    if (FanpayEventType.TRANSFER_COMPLETED.eventType().equals(eventType)
      || FanpayEventType.TRANSFER_FAILED.eventType().equals(eventType)) {
      return now.plus(30, ChronoUnit.MINUTES);
    }
    return now.plus(60, ChronoUnit.MINUTES);
  }
}
