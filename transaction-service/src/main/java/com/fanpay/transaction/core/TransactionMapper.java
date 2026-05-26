package com.fanpay.transaction.core;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.mapstruct.Mapper;

import com.fanpay.transaction.core.dto.TransactionResponse;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Collections;
import java.util.Map;

@Mapper(componentModel = "spring")
public abstract class TransactionMapper {

  @Autowired
  protected ObjectMapper objectMapper;

  @Mapping(target = "metadata", source = "metadata", qualifiedByName = "jsonToMap")
  public abstract TransactionResponse toResponse(Transaction transaction);

  @Named("jsonToMap")
  protected Map<String, Object> jsonToMap(String json) {
    if (json == null || json.isBlank()) {
      return Collections.emptyMap();
    }

    try {
      return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
      });
    } catch (Exception e) {
      return Collections.emptyMap();
    }
  }
}
