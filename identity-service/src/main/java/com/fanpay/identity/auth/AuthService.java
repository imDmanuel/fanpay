package com.fanpay.identity.auth;

import java.util.UUID;

import com.fanpay.identity.auth.events.UserRegisteredEvent;
import com.fanpay.identity.outbox.OutboxEvent;
import com.fanpay.identity.outbox.OutboxEventRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fanpay.identity.auth.exceptions.EmailAlreadyRegisteredException;
import com.fanpay.identity.auth.exceptions.InvalidCredentialsException;
import com.fanpay.identity.auth.exceptions.InvalidRefreshTokenException;
import com.fanpay.identity.auth.exceptions.RefreshTokenReuseDetectedException;
import com.fanpay.identity.auth.exceptions.UserNotFoundException;
import com.fanpay.identity.token.JwtService;
import com.fanpay.identity.user.User;
import com.fanpay.identity.user.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OutboxEventRepository outboxEventRepository;
  private final ObjectMapper objectMapper;

  @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering user for email={}", request.getEmail());
        if (userRepository.existsByEmail(request.getEmail())) {
            log.info("Registration rejected because email already exists: {}", request.getEmail());
            throw new EmailAlreadyRegisteredException(request.getEmail());
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .role(User.Role.USER)
                .build();
        userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        user.setRefreshToken(jwtService.hashToken(refreshToken));
        userRepository.save(user);

        JsonNode payload = serializePayload(user.getId(), user.getEmail(), user.getFullName());

        outboxEventRepository.save(OutboxEvent.builder()
          .id(UUID.randomUUID())
          .aggregateId(user.getId().toString())
          .eventType("UserRegistered")
          .payload(payload)
          .published(false)
          .build()
        );

      log.info("User registered successfully with userId={}", user.getId());

      return new AuthResponse(accessToken, refreshToken);

    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.info("Authenticating user for email={}", request.getEmail());
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        user.setRefreshToken(jwtService.hashToken(refreshToken));
        userRepository.save(user);
        log.info("User authenticated successfully for userId={}", user.getId());

        return new AuthResponse(accessToken, refreshToken);
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        log.info("Refreshing access token");
        if (!jwtService.isTokenValid(refreshToken)) {
            log.info("Refresh token rejected because it is invalid or expired");
            throw new InvalidRefreshTokenException();
        }

        UUID userId = jwtService.extractUserId(refreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        if (!jwtService.hashToken(refreshToken).equals(user.getRefreshToken())) {
            log.info("Refresh token reuse detected for userId={}", user.getId());
            throw new RefreshTokenReuseDetectedException();
        }

        String newAccessToken = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);
        user.setRefreshToken(jwtService.hashToken(newRefreshToken));
        userRepository.save(user);
        log.info("Token refresh completed for userId={}", user.getId());

        return new AuthResponse(newAccessToken, newRefreshToken);
    }

    private JsonNode serializePayload(UUID userId, String email, String fullName) {
      try {
        return objectMapper.valueToTree(new UserRegisteredEvent(userId, email, fullName));
      }catch (Exception e){
        throw new RuntimeException("Failed to serialize outbox payload", e);
      }
    }
}
