package com.fanpay.wallet.account;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fanpay.wallet.common.Currency;

@Repository
public interface WalletAccountRepository extends JpaRepository<WalletAccount, String> {
    List<WalletAccount> findByWalletId(String walletId);

    Optional<WalletAccount> findByWalletIdAndCurrency(String walletId, Currency currency);

    boolean existsByWalletIdAndCurrency(String walletId, Currency currency);
}
