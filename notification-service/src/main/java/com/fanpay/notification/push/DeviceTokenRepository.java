package com.fanpay.notification.push;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DeviceTokenRepository extends JpaRepository<DeviceToken, UUID> {

  List<DeviceToken> findByUserId(UUID userId);

  Optional<DeviceToken> findByUserIdAndToken(UUID userId, String token);
}
