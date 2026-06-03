package com.fanpay.identity.user;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.fanpay.identity.auth.exceptions.UserNotFoundException;
import com.fanpay.identity.user.dto.UserProfileResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

  private final UserRepository userRepository;

  public UserProfileResponse getUserProfile(UUID userId) {
    User user = userRepository.findById(userId)
      .orElseThrow(() -> new UserNotFoundException(userId));

    return new UserProfileResponse(user.getId(), user.getEmail(), user.getFullName());
  }
}
