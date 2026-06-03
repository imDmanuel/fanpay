package com.fanpay.transaction.deposit;

import com.fanpay.transaction.client.WalletClient;
import com.fanpay.transaction.client.dto.CreditDebitRequest;
import com.fanpay.transaction.common.TransactionStatus;
import com.fanpay.transaction.common.TransactionType;
import com.fanpay.transaction.common.error.ApiError;
import com.fanpay.transaction.core.Transaction;
import com.fanpay.transaction.core.TransactionMapper;
import com.fanpay.transaction.core.TransactionRepository;
import com.fanpay.transaction.deposit.dto.DepositRequest;
import com.fanpay.transaction.core.dto.TransactionResponse;
import com.fanpay.transaction.core.dto.WalletAccountResponse;
import com.fanpay.transaction.core.exceptions.TransactionFailedException;
import com.fanpay.transaction.outbox.DepositCompletedOutboxWriter;
import com.fanpay.transaction.outbox.DepositFailedOutboxWriter;
import com.fanpay.transaction.outbox.OutboxWriteGuard;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepositService {

  private final TransactionMapper transactionMapper;
  private final WalletClient walletClient;
  private final TransactionRepository transactionRepository;
  private final ObjectMapper objectMapper;
  private final DepositCompletedOutboxWriter depositCompletedOutboxWriter;
  private final DepositFailedOutboxWriter depositFailedOutboxWriter;

  @Transactional(noRollbackFor = TransactionFailedException.class)
  public TransactionResponse deposit(UUID userId, DepositRequest request) {
    Optional<Transaction> duplicateTransaction = transactionRepository
      .findByUserIdAndTypeAndIdempotencyKey(userId, TransactionType.DEPOSIT, request.idempotencyKey());

    if (duplicateTransaction.isPresent()) {
      return transactionMapper.toResponse(duplicateTransaction.get());
    }

    WalletAccountResponse account = walletClient.getAccountByUserIdAndCurrency(userId, request.currency());

    String metadata = serializeMetadata(Map.of(
      "accountId", account.id().toString()));

    Transaction transaction = Transaction.builder()
      .userId(userId)
      .amount(request.amount())
      .currency(request.currency())
      .idempotencyKey(request.idempotencyKey())
      .status(TransactionStatus.PENDING)
      .type(TransactionType.DEPOSIT)
      .metadata(metadata)
      .build();

    transactionRepository.saveAndFlush(transaction);

    try {
      walletClient.creditAccount(account.id(), new CreditDebitRequest(request.amount()));

    } catch (Exception e) {
      String failureMessage = extractErrorMessage(e, "Failed to credit account");
      updateStatus(transaction, TransactionStatus.FAILED);
      OutboxWriteGuard.run(
        "deposit failed, transactionId=" + transaction.getId(),
        () -> depositFailedOutboxWriter.write(transaction, failureMessage));
      throw new TransactionFailedException(failureMessage, e);
    }

    updateStatus(transaction, TransactionStatus.COMPLETED);
    transactionRepository.saveAndFlush(transaction);

    OutboxWriteGuard.run(
      "deposit completed, transactionId=" + transaction.getId(),
      () -> depositCompletedOutboxWriter.write(transaction));

    return transactionMapper.toResponse(transaction);
  }

  private void updateStatus(Transaction transaction, TransactionStatus status) {
    transaction.setStatus(status);
    transactionRepository.save(transaction);
  }

  private String serializeMetadata(Map<String, Object> data) {
    try {
      return objectMapper.writeValueAsString(data);
    } catch (Exception e) {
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
