package com.fanpay.notification.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fanpay.notification.content.NotificationTemplateKey;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false)
  private UUID userId;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private NotificationChannel channel;

  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private NotificationStatus status;

  @Column(nullable = false)
  private String eventType;

  @Column(nullable = false)
  private String referenceId;

  @Enumerated(EnumType.STRING)
  private NotificationTemplateKey templateKey;

  private String title;

  @Column(columnDefinition = "TEXT")
  private String body;

  private String deepLink;

  private Instant readAt;

  private Instant expiresAt;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(nullable = false, columnDefinition = "jsonb")
  private JsonNode payload;

  @Column(nullable = false)
  private int retryCount = 0;

  @CreationTimestamp
  @Column(nullable = false, updatable = false)
  private Instant createdAt;

  private Instant sentAt;

  public boolean isExpired(Instant now) {
    return expiresAt != null && now.isAfter(expiresAt);
  }
}
