package com.fanpay.notification.dto;

import java.util.UUID;

public record UserRegisteredEvent(
  UUID userId,
  String email,
  String fullName
) {
}
