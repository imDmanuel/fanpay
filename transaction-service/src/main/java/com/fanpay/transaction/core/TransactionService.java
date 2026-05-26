package com.fanpay.transaction.core;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import feign.FeignException;

import com.fanpay.transaction.client.WalletClient;
import com.fanpay.transaction.common.TransactionStatus;
import com.fanpay.transaction.common.error.ApiError;
import com.fanpay.transaction.core.dto.PaginatedResponse;
import com.fanpay.transaction.core.dto.TransactionResponse;
import com.fanpay.transaction.core.exceptions.TransactionNotFoundException;

import lombok.RequiredArgsConstructor;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {
  private final TransactionRepository transactionRepository;
  private final TransactionMapper transactionMapper;
  private final WalletClient walletClient;
  private final ObjectMapper objectMapper;

  @Transactional(readOnly = true)
  public TransactionResponse getUserTransaction(UUID userId, UUID transactionId) {

    Transaction transaction = transactionRepository
      .findByIdAndUserId(transactionId, userId)
      .orElseThrow(() -> new TransactionNotFoundException(transactionId));

    return transactionMapper.toResponse(transaction);
  }

  @Transactional(readOnly = true)
  public PaginatedResponse<TransactionResponse> getUserTransactions(UUID userId, Pageable pageable) {
    Page<Transaction> transactions = transactionRepository.findAllByUserId(userId,
      pageable);

    List<TransactionResponse> content = transactions
      .getContent()
      .stream()
      .map(transactionMapper::toResponse)
      .toList();

    return new PaginatedResponse<>(content,
      transactions.getNumber(),
      transactions.getSize(),
      transactions.getTotalElements(),
      transactions.getTotalPages(),
      transactions.hasNext(),
      transactions.hasPrevious());
  }

  private  void updateStatus(Transaction transaction, TransactionStatus status){
    transaction.setStatus(status);
    transactionRepository.save(transaction);
  }

  private String serializeMetadata(Map<String, Object> data) {
    try{
      return objectMapper.writeValueAsString(data);
    }catch (Exception e){
      throw new RuntimeException("Failed to serialize metadata", e);
    }
  }

  private String extractErrorMessage(Exception exception, String fallback) {
    if (exception instanceof FeignException feignException) {
      String responseBody = feignException.contentUTF8();
      if (responseBody != null && !responseBody.isBlank()) {
        try {
          ApiError apiError = objectMapper.readValue(responseBody, ApiError.class);
          if (apiError.message() != null && !apiError.message().isBlank()) {
            return apiError.message();
          }
        } catch (IOException ignored) {
          // Fall back to Feign's own message if the downstream body can't be parsed.
        }
      }
    }

    if (exception.getMessage() != null && !exception.getMessage().isBlank()) {
      return exception.getMessage();
    }

    return fallback;
  }


}
