package com.fanpay.wallet.account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fanpay.wallet.common.Currency;

@Repository
public interface WalletAccountRepository extends JpaRepository<WalletAccount, UUID> {
    List<WalletAccount> findByWalletId(UUID walletId);

    Optional<WalletAccount> findByWalletIdAndCurrency(UUID walletId, Currency currency);

    boolean existsByWalletIdAndCurrency(UUID walletId, Currency currency);
}
