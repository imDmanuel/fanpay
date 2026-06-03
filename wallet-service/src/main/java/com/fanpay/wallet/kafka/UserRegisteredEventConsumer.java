package com.fanpay.wallet.kafka;

import com.fanpay.events.FanpayKafkaTopics;
import com.fanpay.wallet.core.WalletService;
import com.fanpay.wallet.core.exceptions.WalletExistsException;
import com.fanpay.wallet.kafka.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserRegisteredEventConsumer {

  private final WalletService walletService;

  @KafkaListener(topics = FanpayKafkaTopics.USER_REGISTERED, groupId = "wallet-service")
  public void onUserRegistered(UserRegisteredEvent event) {
    log.info("Received UserRegistered event for userId={}", event.userId());

    try{
      walletService.createWallet(event.userId());
      log.info("Wallet created for userId={}", event.userId());
    }catch(WalletExistsException e){
      log.info("Wallet already exists for userId={}, skipping", event.userId());
    }
  }
}
