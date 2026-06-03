package com.fanpay.identity.user.dto;

import java.util.UUID;

public record UserProfileResponse(
  UUID userId,
  String email,
  String fullName
) {
}
