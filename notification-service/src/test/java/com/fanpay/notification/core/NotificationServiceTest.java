package com.fanpay.notification.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.event.NotificationPlan;
import com.fanpay.notification.planning.ExpiryRules;

class NotificationServiceTest {

  private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
  private final NotificationDispatcher notificationDispatcher = mock(NotificationDispatcher.class);
  private final NotificationDeliveryService notificationDeliveryService = mock(NotificationDeliveryService.class);
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final ExpiryRules expiryRules = new ExpiryRules();
  private final NotificationService notificationService = new NotificationService(
    notificationRepository,
    notificationDispatcher,
    notificationDeliveryService,
    objectMapper,
    expiryRules
  );

  @Test
  void processesPlanThroughLifecycle() {
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();
    Notification notification = TestFixtures.notification(plan.channel(), NotificationStatus.PENDING);

    when(notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(), plan.channel(), plan.eventType(), plan.referenceId()))
      .thenReturn(Optional.empty());
    when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

    notificationService.onUserRegistered(TestFixtures.userRegisteredEvent());

    verify(notificationDeliveryService, times(2)).deliver(any(), any(), eq(notificationDispatcher));
  }

  @Test
  void skipsSentNotifications() {
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();
    Notification sent = TestFixtures.notification(plan.channel(), NotificationStatus.SENT);

    when(notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      any(), eq(NotificationChannel.EMAIL), any(), any()))
      .thenReturn(Optional.of(sent));
    when(notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      any(), eq(NotificationChannel.IN_APP), any(), any()))
      .thenReturn(Optional.empty());
    when(notificationRepository.save(any(Notification.class)))
      .thenReturn(TestFixtures.notification(NotificationChannel.IN_APP, NotificationStatus.PENDING));

    notificationService.onUserRegistered(TestFixtures.userRegisteredEvent());

    verify(notificationDeliveryService, times(1)).deliver(any(), any(), eq(notificationDispatcher));
  }

  @Test
  void continuesWhenDeliveryThrows() {
    Notification notification = TestFixtures.notification(NotificationChannel.EMAIL, NotificationStatus.PENDING);

    when(notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      any(), any(), any(), any()))
      .thenReturn(Optional.empty());
    when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
    doThrow(new IllegalStateException("boom"))
      .when(notificationDeliveryService).deliver(any(), any(), eq(notificationDispatcher));

    assertThatCode(() -> notificationService.onUserRegistered(TestFixtures.userRegisteredEvent()))
      .doesNotThrowAnyException();
  }

  @Test
  void retriesFailedNotificationOnRedelivery() {
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();
    Notification failed = TestFixtures.notification(plan.channel(), NotificationStatus.FAILED);

    when(notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(), plan.channel(), plan.eventType(), plan.referenceId()))
      .thenReturn(Optional.of(failed));
    when(notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      any(), eq(NotificationChannel.IN_APP), any(), any()))
      .thenReturn(Optional.empty());
    when(notificationRepository.save(any(Notification.class)))
      .thenReturn(TestFixtures.notification(NotificationChannel.IN_APP, NotificationStatus.PENDING));

    notificationService.onUserRegistered(TestFixtures.userRegisteredEvent());

    verify(notificationDeliveryService).deliver(eq(failed), any(), eq(notificationDispatcher));
  }

  @Test
  void onePlanFailureDoesNotBlockNextPlan() {
    Notification notification = TestFixtures.notification(NotificationChannel.EMAIL, NotificationStatus.PENDING);

    when(notificationRepository.findByUserIdAndChannelAndEventTypeAndReferenceId(
      any(), any(), any(), any()))
      .thenReturn(Optional.empty());
    when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
    doThrow(new IllegalStateException("boom"))
      .doNothing()
      .when(notificationDeliveryService).deliver(any(), any(), eq(notificationDispatcher));

    assertThatCode(() -> notificationService.onUserRegistered(TestFixtures.userRegisteredEvent()))
      .doesNotThrowAnyException();

    verify(notificationDeliveryService, times(2)).deliver(any(), any(), eq(notificationDispatcher));
  }
}
