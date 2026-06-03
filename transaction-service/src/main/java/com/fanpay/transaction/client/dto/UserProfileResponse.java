package com.fanpay.transaction.client.dto;

import java.util.UUID;

public record UserProfileResponse(
  UUID userId,
  String email,
  String fullName
) {
}
