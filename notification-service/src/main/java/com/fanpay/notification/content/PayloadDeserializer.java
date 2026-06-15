package com.fanpay.notification.content;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PayloadDeserializer {

  private final ObjectMapper objectMapper;

  public <T> T toValue(JsonNode payload, Class<T> type) {
    try {
      return objectMapper.treeToValue(payload, type);
    } catch (Exception ex) {
      throw new IllegalArgumentException("Cannot deserialize payload for " + type.getSimpleName(), ex);
    }
  }
}
