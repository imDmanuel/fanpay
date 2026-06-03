package com.fanpay.transaction.core;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fanpay.transaction.common.TransactionType;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

  Optional<Transaction> findByIdAndUserId(UUID id, UUID userId);

  Optional<Transaction> findByUserIdAndTypeAndIdempotencyKey(
      UUID userId, TransactionType type, String idempotencyKey);

  Page<Transaction> findAllByUserId(UUID userId, Pageable pageable);

}
