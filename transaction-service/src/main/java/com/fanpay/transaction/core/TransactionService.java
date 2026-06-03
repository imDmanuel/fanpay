package com.fanpay.transaction.core;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fanpay.transaction.core.dto.PaginatedResponse;
import com.fanpay.transaction.core.dto.TransactionResponse;
import com.fanpay.transaction.core.exceptions.TransactionNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TransactionService {

  private final TransactionRepository transactionRepository;
  private final TransactionMapper transactionMapper;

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
}
