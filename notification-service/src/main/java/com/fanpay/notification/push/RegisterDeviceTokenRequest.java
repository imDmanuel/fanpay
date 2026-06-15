package com.fanpay.notification.push;

import java.time.Instant;
import java.util.UUID;

public record RegisterDeviceTokenRequest(
  String token,
  DevicePlatform platform
) {
}
