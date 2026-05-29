package com.fanpay.notification.core;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
  public boolean existsByUserIdAndChannelAndEventTypeAndReferenceId(UUID userId,
                                                                    NotificationChannel channel,
                                                                    String eventType,
                                                                    String referenceId
  );
}
