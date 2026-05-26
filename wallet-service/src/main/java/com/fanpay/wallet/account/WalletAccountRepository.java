package com.fanpay.wallet.account;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.fanpay.wallet.common.Currency;

import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;

@Repository
public interface WalletAccountRepository extends JpaRepository<WalletAccount, UUID> {
    List<WalletAccount> findByWalletId(UUID walletId);

    Optional<WalletAccount> findByWalletIdAndCurrency(UUID walletId, Currency currency);

    boolean existsByWalletIdAndCurrency(UUID walletId, Currency currency);

    @Modifying
    @Transactional
    @Query("UPDATE WalletAccount wa SET wa.balance = wa.balance - :amount WHERE wa.id = :id AND wa.balance >= :amount")
    int debitBalance(@Param("id") UUID id, @Param("amount") BigDecimal amount);

    @Modifying
    @Transactional
    @Query("UPDATE WalletAccount wa SET wa.balance = wa.balance + :amount WHERE wa.id = :id")
    int creditBalance(@Param("id") UUID id, @Param("amount") BigDecimal amount);
}
