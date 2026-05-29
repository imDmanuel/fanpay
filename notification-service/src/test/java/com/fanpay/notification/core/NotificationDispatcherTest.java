package com.fanpay.notification.core;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.event.NotificationPlan;

class NotificationDispatcherTest {

  @Test
  void dispatchesToChannelHandler() {
    NotificationChannelHandler handler = mock(NotificationChannelHandler.class);
    when(handler.channel()).thenReturn(NotificationChannel.EMAIL);
    NotificationDispatcher dispatcher = new NotificationDispatcher(List.of(handler));
    Notification notification = TestFixtures.notification(NotificationChannel.EMAIL, NotificationStatus.PROCESSING);
    NotificationPlan plan = TestFixtures.welcomeEmailPlan();

    dispatcher.dispatch(notification, plan);

    verify(handler).send(notification, plan);
  }

  @Test
  void failsWhenNoHandlerExistsForChannel() {
    NotificationDispatcher dispatcher = new NotificationDispatcher(List.of());
    Notification notification = Notification.builder()
      .id(UUID.fromString("33333333-3333-3333-3333-333333333333"))
      .userId(TestFixtures.USER_ID)
      .channel(NotificationChannel.EMAIL)
      .status(NotificationStatus.PROCESSING)
      .eventType(TestFixtures.EVENT_TYPE)
      .referenceId(TestFixtures.REFERENCE_ID)
      .payload(TestFixtures.welcomeEmailPlan().payload())
      .retryCount(0)
      .build();

    assertThatThrownBy(() -> dispatcher.dispatch(notification, TestFixtures.welcomeEmailPlan()))
      .isInstanceOf(IllegalStateException.class)
      .hasMessage("No handler registered for channel EMAIL");
  }
}
