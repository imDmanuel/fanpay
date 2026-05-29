package com.fanpay.notification.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.event.NotificationEventRouter;
import com.fanpay.notification.event.NotificationPlan;

class NotificationServiceTest {

  private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
  private final NotificationDispatcher notificationDispatcher = mock(NotificationDispatcher.class);
  private final NotificationEventRouter notificationEventRouter = mock(NotificationEventRouter.class);
  private final NotificationService notificationService = new NotificationService(notificationRepository, notificationDispatcher, notificationEventRouter);

  @Test
  void processesPlanThroughLifecycle() {
    List<Notification> savedNotifications = new ArrayList<>();
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();

    when(notificationEventRouter.route(TestFixtures.userRegisteredEvent())).thenReturn(List.of(plan));
    when(notificationRepository.existsByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(), plan.channel(), plan.eventType(), plan.referenceId()))
      .thenReturn(false);
    when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
      Notification snapshot = TestFixtures.copy(invocation.getArgument(0));
      savedNotifications.add(snapshot);
      return TestFixtures.copy(snapshot);
    });

    notificationService.handle(TestFixtures.userRegisteredEvent());

    verify(notificationDispatcher).dispatch(any(Notification.class), any(NotificationPlan.class));
    assertThat(savedNotifications).hasSize(3);
    assertThat(savedNotifications.get(0).getStatus()).isEqualTo(NotificationStatus.PENDING);
    assertThat(savedNotifications.get(1).getStatus()).isEqualTo(NotificationStatus.PROCESSING);
    assertThat(savedNotifications.get(2).getStatus()).isEqualTo(NotificationStatus.SENT);
    assertThat(savedNotifications.get(2).getSentAt()).isNotNull();
    assertThat(savedNotifications.get(2).getSentAt()).isBeforeOrEqualTo(Instant.now());
  }

  @Test
  void skipsDuplicateNotifications() {
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();

    when(notificationEventRouter.route(TestFixtures.userRegisteredEvent())).thenReturn(List.of(plan));
    when(notificationRepository.existsByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(), plan.channel(), plan.eventType(), plan.referenceId()))
      .thenReturn(true);

    notificationService.handle(TestFixtures.userRegisteredEvent());

    verify(notificationRepository).existsByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(), plan.channel(), plan.eventType(), plan.referenceId());
  }

  @Test
  void marksNotificationAsFailedWhenDispatchThrows() {
    List<Notification> savedNotifications = new ArrayList<>();
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();

    when(notificationEventRouter.route(TestFixtures.userRegisteredEvent())).thenReturn(List.of(plan));
    when(notificationRepository.existsByUserIdAndChannelAndEventTypeAndReferenceId(
      plan.userId(), plan.channel(), plan.eventType(), plan.referenceId()))
      .thenReturn(false);
    when(notificationRepository.save(any(Notification.class))).thenAnswer(invocation -> {
      Notification snapshot = TestFixtures.copy(invocation.getArgument(0));
      savedNotifications.add(snapshot);
      return TestFixtures.copy(snapshot);
    });
    doThrow(new IllegalStateException("boom")).when(notificationDispatcher).dispatch(any(Notification.class), any(NotificationPlan.class));

    assertThatThrownBy(() -> notificationService.handle(TestFixtures.userRegisteredEvent()))
      .isInstanceOf(IllegalStateException.class)
      .hasMessage("boom");

    assertThat(savedNotifications).hasSize(3);
    assertThat(savedNotifications.get(0).getStatus()).isEqualTo(NotificationStatus.PENDING);
    assertThat(savedNotifications.get(1).getStatus()).isEqualTo(NotificationStatus.PROCESSING);
    assertThat(savedNotifications.get(2).getStatus()).isEqualTo(NotificationStatus.FAILED);
    assertThat(savedNotifications.get(2).getRetryCount()).isEqualTo(1);
  }
}
