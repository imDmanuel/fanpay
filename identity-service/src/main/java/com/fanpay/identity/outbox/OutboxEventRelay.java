package com.fanpay.identity.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxEventRelay {

  private final OutboxEventRepository outboxEventRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;

  @Scheduled(fixedDelay = 5000)
  @Transactional
  public void relay() {

    log.info("relay is polling for events");
    List<OutboxEvent> events = outboxEventRepository.findTop10ByPublishedFalseOrderByCreatedAtAsc();

    for (OutboxEvent event : events) {
      try {
        kafkaTemplate.send(resolveTopicFor(event.getEventType()),
          event.getAggregateId(),
          event.getPayload().toString());

        event.setPublished(true);
        outboxEventRepository.save(event);
        log.info("Outbox Event published: type={} aggregateId={}",
          event.getEventType(), event.getAggregateId());

      } catch (Exception e) {
        log.error("Failed to publish Outbox event: type={} aggregateId={} error={}",
          event.getEventType(), event.getAggregateId(), e.getMessage());
      }
    }
  }

  private String resolveTopicFor(String eventType) {
    return switch (eventType){
      case "UserRegistered" -> "user.registered";
      default -> throw new IllegalArgumentException("Unknown event type: " + eventType);
    };
  }
}
