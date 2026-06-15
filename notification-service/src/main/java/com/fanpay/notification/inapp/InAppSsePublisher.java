package com.fanpay.notification.inapp;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class InAppSsePublisher {

  private static final long EMITTER_TIMEOUT_MS = 30 * 60 * 1000L;

  private final Map<UUID, List<SseEmitter>> subscribers = new ConcurrentHashMap<>();

  public SseEmitter subscribe(UUID userId) {
    SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
    subscribers.computeIfAbsent(userId, ignored -> new CopyOnWriteArrayList<>()).add(emitter);

    emitter.onCompletion(() -> remove(userId, emitter));
    emitter.onTimeout(() -> remove(userId, emitter));
    emitter.onError(ex -> remove(userId, emitter));

    return emitter;
  }

  public void publish(UUID userId, InAppNotificationDto dto) {
    for (SseEmitter emitter : subscribers.getOrDefault(userId, List.of())) {
      try {
        emitter.send(SseEmitter.event().name("notification").data(dto));
      } catch (IOException ex) {
        log.warn("SSE publish failed for userId={}, removing emitter", userId);
        remove(userId, emitter);
      }
    }
  }

  @Scheduled(fixedRate = 15000)
  public void heartbeat() {
    subscribers.forEach((userId, emitters) -> {
      for (SseEmitter emitter : emitters) {
        try {
          emitter.send(SseEmitter.event().comment("heartbeat"));
        } catch (IOException ex) {
          remove(userId, emitter);
        }
      }
    });
  }

  private void remove(UUID userId, SseEmitter emitter) {
    List<SseEmitter> emitters = subscribers.get(userId);
    if (emitters != null) {
      emitters.remove(emitter);
      if (emitters.isEmpty()) {
        subscribers.remove(userId);
      }
    }
  }
}
