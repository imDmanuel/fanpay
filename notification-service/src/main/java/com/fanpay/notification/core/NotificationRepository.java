package com.fanpay.notification.core;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

  boolean existsByUserIdAndChannelAndEventTypeAndReferenceIdAndStatusIn(
      UUID userId,
      NotificationChannel channel,
      String eventType,
      String referenceId,
      Collection<NotificationStatus> statuses);

  Optional<Notification> findByUserIdAndChannelAndEventTypeAndReferenceId(
      UUID userId,
      NotificationChannel channel,
      String eventType,
      String referenceId);

  Page<Notification> findByUserIdAndChannelOrderByCreatedAtDesc(
      UUID userId,
      NotificationChannel channel,
      Pageable pageable);

  Page<Notification> findByUserIdAndChannelAndReadAtIsNullOrderByCreatedAtDesc(
      UUID userId,
      NotificationChannel channel,
      Pageable pageable);

  List<Notification> findByStatusAndChannelAndRetryCountLessThan(
      NotificationStatus status,
      NotificationChannel channel,
      int maxRetryCount);

  Optional<Notification> findByIdAndUserId(UUID id, UUID userId);
}
