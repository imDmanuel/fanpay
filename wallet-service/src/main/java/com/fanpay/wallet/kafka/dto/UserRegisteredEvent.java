package com.fanpay.wallet.kafka.dto;

import java.util.UUID;

public record UserRegisteredEvent(
  UUID userId,
  String email,
  String fullName
) {

}
