package com.fanpay.identity.auth.events;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserRegisteredEventPublisher {
  private static final String TOPIC = "user.registered";

  private final KafkaTemplate<String, UserRegisteredEvent> kafkaTemplate;

  public  void publish(UserRegisteredEvent event){
    log.info("Publishing UserRegisteredEvent to topic: {} for userId: {}", TOPIC, event.userId());
    kafkaTemplate.send(TOPIC, event.userId().toString(), event);
  }
}
