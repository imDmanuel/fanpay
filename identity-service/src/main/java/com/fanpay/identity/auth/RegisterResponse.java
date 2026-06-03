package com.fanpay.identity.auth;

import java.util.UUID;

public record RegisterResponse(
  UUID userId,
  String email,
  String message
) {
}
