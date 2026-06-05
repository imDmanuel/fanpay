package com.fanpay.transaction.client;

import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.fanpay.transaction.client.dto.UserProfileResponse;

@FeignClient(name = "identity-service", url = "${fanpay.services.identity-url:http://localhost:8081}", fallbackFactory = IdentityClientFallbackFactory.class)
public interface IdentityClient {

  @GetMapping("/api/v1/internal/users/{userId}")
  UserProfileResponse getUser(@PathVariable UUID userId);
}
