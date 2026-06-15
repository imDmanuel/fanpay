package com.fanpay.notification.inapp;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.fanpay.notification.core.Notification;
import com.fanpay.notification.core.NotificationChannel;
import com.fanpay.notification.core.NotificationRepository;
import com.fanpay.notification.inapp.exceptions.NotificationNotFoundException;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class InAppNotificationController {

  private final NotificationRepository notificationRepository;
  private final InAppSsePublisher inAppSsePublisher;

  @GetMapping
  public Page<InAppNotificationDto> listNotifications(
    @RequestHeader("X-User-Id") UUID userId,
    @RequestParam(defaultValue = "false") boolean unreadOnly,
    @RequestParam(defaultValue = "0") int page,
    @RequestParam(defaultValue = "20") int size
  ) {
    PageRequest pageable = PageRequest.of(page, size);
    Page<Notification> notifications = unreadOnly
      ? notificationRepository.findByUserIdAndChannelAndReadAtIsNullOrderByCreatedAtDesc(
        userId, NotificationChannel.IN_APP, pageable)
      : notificationRepository.findByUserIdAndChannelOrderByCreatedAtDesc(
        userId, NotificationChannel.IN_APP, pageable);

    return notifications.map(this::toDto);
  }

  @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(@RequestHeader("X-User-Id") UUID userId) {
    return inAppSsePublisher.subscribe(userId);
  }

  @PatchMapping("/{id}/read")
  public ResponseEntity<InAppNotificationDto> markRead(
    @RequestHeader("X-User-Id") UUID userId,
    @PathVariable UUID id
  ) {
    Notification notification = notificationRepository.findByIdAndUserId(id, userId)
      .filter(n -> n.getChannel() == NotificationChannel.IN_APP)
      .orElseThrow(() -> new NotificationNotFoundException(id));

    if (notification.getReadAt() == null) {
      notification.setReadAt(Instant.now());
      notificationRepository.save(notification);
    }

    return ResponseEntity.ok(toDto(notification));
  }

  private InAppNotificationDto toDto(Notification notification) {
    return new InAppNotificationDto(
      notification.getId(),
      notification.getUserId(),
      notification.getEventType(),
      notification.getTitle(),
      notification.getBody(),
      notification.getDeepLink(),
      notification.getCreatedAt(),
      notification.getReadAt()
    );
  }
}
