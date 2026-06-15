package com.fanpay.notification.push;

import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/notifications/device-tokens")
@RequiredArgsConstructor
public class DeviceTokenController {

  private final DeviceTokenRepository deviceTokenRepository;

  @PostMapping
  public ResponseEntity<Void> register(
    @RequestHeader("X-User-Id") UUID userId,
    @RequestBody RegisterDeviceTokenRequest request
  ) {
    deviceTokenRepository.findByUserIdAndToken(userId, request.token())
      .ifPresentOrElse(
        existing -> {
          existing.setPlatform(request.platform());
          existing.setLastSeenAt(Instant.now());
          deviceTokenRepository.save(existing);
        },
        () -> deviceTokenRepository.save(DeviceToken.builder()
          .userId(userId)
          .token(request.token())
          .platform(request.platform())
          .lastSeenAt(Instant.now())
          .build())
      );

    return ResponseEntity.status(HttpStatus.CREATED).build();
  }

  @DeleteMapping("/{token}")
  public ResponseEntity<Void> delete(
    @RequestHeader("X-User-Id") UUID userId,
    @PathVariable String token
  ) {
    deviceTokenRepository.findByUserIdAndToken(userId, token)
      .ifPresent(deviceTokenRepository::delete);
    return ResponseEntity.noContent().build();
  }
}
