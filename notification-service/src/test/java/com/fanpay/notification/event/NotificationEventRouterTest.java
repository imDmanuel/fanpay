package com.fanpay.notification.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fanpay.notification.TestFixtures;
import com.fanpay.notification.dto.UserRegisteredEvent;

class NotificationEventRouterTest {

  @Test
  void routesToMatchingHandler() {
    @SuppressWarnings("unchecked")
    NotificationEventHandler<UserRegisteredEvent> handler = mock(NotificationEventHandler.class);
    NotificationPlan expectedPlan = TestFixtures.welcomeEmailPlan();

    when(handler.eventClass()).thenReturn(UserRegisteredEvent.class);
    when(handler.plan(TestFixtures.userRegisteredEvent())).thenReturn(List.of(expectedPlan));

    NotificationEventRouter router = new NotificationEventRouter(List.of(handler));

    List<NotificationPlan> plans = router.route(TestFixtures.userRegisteredEvent());

    assertThat(plans).containsExactly(expectedPlan);
  }

  @Test
  void failsWhenNoHandlerMatches() {
    @SuppressWarnings("unchecked")
    NotificationEventHandler<Object> handler = mock(NotificationEventHandler.class);

    when(handler.eventClass()).thenReturn((Class) UserRegisteredEvent.class);

    NotificationEventRouter router = new NotificationEventRouter(List.of(handler));

    assertThatThrownBy(() -> router.route(new StringBuilder("no-match")))
      .isInstanceOf(IllegalStateException.class)
      .hasMessageContaining("No notification event handler registered");
  }
}
