package com.fanpay.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.UUID;

import com.fanpay.events.FanpayEventType;
import com.fanpay.identity.outbox.OutboxEvent;
import com.fanpay.identity.outbox.OutboxEventRepository;
import com.fanpay.identity.token.JwtService;
import com.fanpay.identity.user.User;
import com.fanpay.identity.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceRegisterTest {

  @Test
  void registerReturnsMessageOnlyAndWritesUserRegisteredOutboxEvent() {
    UserRepository userRepository = Mockito.mock(UserRepository.class);
    PasswordEncoder passwordEncoder = Mockito.mock(PasswordEncoder.class);
    JwtService jwtService = Mockito.mock(JwtService.class);
    OutboxEventRepository outboxEventRepository = Mockito.mock(OutboxEventRepository.class);
    ObjectMapper objectMapper = new ObjectMapper();

    AuthService authService = new AuthService(
      userRepository,
      passwordEncoder,
      jwtService,
      outboxEventRepository,
      objectMapper
    );

    String email = "ava@example.com";
    String password = "password123";
    String fullName = "Ava Okafor";
    UUID generatedUserId = UUID.fromString("11111111-1111-1111-1111-111111111111");

    when(userRepository.existsByEmail(email)).thenReturn(false);
    when(passwordEncoder.encode(password)).thenReturn("hashed");

    when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
      User user = invocation.getArgument(0);
      user.setId(generatedUserId);
      return user;
    });

    RegisterRequest request = new RegisterRequest();
    request.setFullName(fullName);
    request.setEmail(email);
    request.setPassword(password);

    RegisterResponse response = authService.register(request);

    assertThat(response.userId()).isEqualTo(generatedUserId);
    assertThat(response.email()).isEqualTo(email);
    assertThat(response.message()).isEqualTo("Registration successful. Please log in.");

    verifyNoInteractions(jwtService);

    ArgumentCaptor<OutboxEvent> outboxCaptor = ArgumentCaptor.forClass(OutboxEvent.class);
    verify(outboxEventRepository).save(outboxCaptor.capture());

    OutboxEvent outboxEvent = outboxCaptor.getValue();
    assertThat(outboxEvent.getAggregateId()).isEqualTo(generatedUserId.toString());
    assertThat(outboxEvent.getEventType()).isEqualTo(FanpayEventType.USER_REGISTERED.eventType());
    assertThat(outboxEvent.getPayload()).isNotNull();
    assertThat(outboxEvent.getPayload().get("userId").asText()).isEqualTo(generatedUserId.toString());
    assertThat(outboxEvent.getPayload().get("email").asText()).isEqualTo(email);
    assertThat(outboxEvent.getPayload().get("fullName").asText()).isEqualTo(fullName);
  }
}
