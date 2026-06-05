package com.fanpay.transaction.transfer;

import com.fanpay.transaction.client.WalletClient;
import com.fanpay.transaction.client.dto.CreditDebitRequest;
import com.fanpay.transaction.common.TransactionStatus;
import com.fanpay.transaction.common.TransactionType;
import com.fanpay.transaction.common.error.ApiError;
import com.fanpay.transaction.core.Transaction;
import com.fanpay.transaction.core.TransactionMapper;
import com.fanpay.transaction.core.TransactionRepository;
import com.fanpay.transaction.core.dto.TransactionResponse;
import com.fanpay.transaction.core.dto.WalletAccountResponse;
import com.fanpay.transaction.core.exceptions.TransactionFailedException;
import com.fanpay.transaction.core.exceptions.TransactionNotFoundException;
import com.fanpay.transaction.outbox.OutboxWriteGuard;
import com.fanpay.transaction.outbox.TransferCompletedOutboxWriter;
import com.fanpay.transaction.outbox.TransferFailedOutboxWriter;
import com.fanpay.transaction.transfer.dto.TransferRequest;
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
public class TransferService {

  private final TransactionRepository transactionRepository;
  private final TransactionMapper transactionMapper;
  private final WalletClient walletClient;
  private final ObjectMapper objectMapper;
  private final TransferCompletedOutboxWriter transferCompletedOutboxWriter;
  private final TransferFailedOutboxWriter transferFailedOutboxWriter;

  @Transactional(noRollbackFor = TransactionFailedException.class)
  public TransactionResponse initiateTransfer(UUID senderUserId, TransferRequest request) {

    Optional<Transaction> duplicateTransaction = transactionRepository
        .findByUserIdAndTypeAndIdempotencyKey(senderUserId, TransactionType.TRANSFER, request.idempotencyKey());
    if (duplicateTransaction.isPresent()) {
      return transactionMapper.toResponse(duplicateTransaction.get());
    }

    WalletAccountResponse senderAccount = walletClient.getAccountByUserIdAndCurrency(senderUserId, request.currency());
    WalletAccountResponse receiverAccount = walletClient.getAccountByUserIdAndCurrency(request.receiverUserId(),
        request.currency());

    UUID transferGroupId = UUID.randomUUID();

    String metadata = serializeMetadata(Map.of(
        "transferGroupId", transferGroupId.toString(),
        "senderAccountId", senderAccount.id().toString(),
        "receiverAccountId", receiverAccount.id().toString(),
        "receiverUserId", request.receiverUserId().toString(),
        "senderUserId", senderUserId.toString(),
        "description", request.description() != null ? request.description() : ""));

    Transaction senderTransaction = Transaction.builder()
        .userId(senderUserId)
        .amount(request.amount())
        .currency(request.currency())
        .idempotencyKey(request.idempotencyKey())
        .transferGroupId(transferGroupId)
        .status(TransactionStatus.PENDING)
        .type(TransactionType.TRANSFER)
        .metadata(metadata)
        .build();

    Transaction receiverTransaction = Transaction.builder()
        .userId(request.receiverUserId())
        .amount(request.amount())
        .currency(request.currency())
        .transferGroupId(transferGroupId)
        .status(TransactionStatus.PENDING)
        .type(TransactionType.TRANSFER)
        .metadata(metadata)
        .build();

    transactionRepository.saveAndFlush(senderTransaction);
    transactionRepository.saveAndFlush(receiverTransaction);

    try {
      walletClient.debitAccount(senderAccount.id(), new CreditDebitRequest(request.amount()));
    } catch (Exception e) {
      String failureMessage = extractErrorMessage(e, "Failed to debit sender account");
      markTransferFailed(senderTransaction, receiverTransaction, failureMessage);
      throw new TransactionFailedException(failureMessage, e);
    }

    try {
      walletClient.creditAccount(receiverAccount.id(), new CreditDebitRequest(request.amount()));
    } catch (Exception e) {
      String creditFailureMessage = extractErrorMessage(e, "Failed to credit receiver account");

      try {
        walletClient.creditAccount(senderAccount.id(), new CreditDebitRequest(request.amount()));
      } catch (Exception rollbackException) {
        String failureMessage = creditFailureMessage + ". Failed to reverse sender debit: "
            + extractErrorMessage(rollbackException, "Rollback failed");
        markTransferFailed(senderTransaction, receiverTransaction, failureMessage);
        throw new TransactionFailedException(failureMessage, rollbackException);
      }

      String failureMessage = creditFailureMessage + ". Sender debit reversed";
      markTransferFailed(senderTransaction, receiverTransaction, failureMessage);
      throw new TransactionFailedException(failureMessage, e);
    }

    updateStatus(senderTransaction, TransactionStatus.COMPLETED);
    updateStatus(receiverTransaction, TransactionStatus.COMPLETED);

    OutboxWriteGuard.run(
        "transfer completed, transferGroupId=" + senderTransaction.getTransferGroupId(),
        () -> transferCompletedOutboxWriter.write(senderTransaction, receiverTransaction));

    Transaction completed = transactionRepository
        .findById(senderTransaction.getId())
        .orElseThrow(() -> new TransactionNotFoundException(senderTransaction.getId()));

    return transactionMapper.toResponse(completed);
  }

  private void markTransferFailed(Transaction senderTransaction, Transaction receiverTransaction,
      String failureMessage) {
    updateStatus(senderTransaction, TransactionStatus.FAILED);
    updateStatus(receiverTransaction, TransactionStatus.FAILED);
    OutboxWriteGuard.run(
        "transfer failed, transferGroupId=" + senderTransaction.getTransferGroupId(),
        () -> transferFailedOutboxWriter.write(senderTransaction, failureMessage));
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
