package com.fanpay.wallet.account;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fanpay.wallet.account.dto.WalletAccountResponse;
import com.fanpay.wallet.account.exceptions.WalletAccountExistsException;
import com.fanpay.wallet.account.exceptions.WalletAccountNotFoundException;
import com.fanpay.wallet.common.Currency;
import com.fanpay.wallet.core.Wallet;
import com.fanpay.wallet.core.WalletRepository;
import com.fanpay.wallet.core.exceptions.WalletNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WalletAccountService {
    private final WalletRepository walletRepository;
    private final WalletAccountRepository walletAccountRepository;

    @Transactional
    public WalletAccountResponse createWalletAccount(String userId, Currency currency) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));

        if (walletAccountRepository.existsByWalletIdAndCurrency(wallet.getId(), currency)) {
            throw new WalletAccountExistsException(wallet.getId(), currency);
        }

        WalletAccount walletAccount = WalletAccount.builder()
                .wallet(wallet)
                .currency(currency)
                .balance(BigDecimal.ZERO)
                .build();

        WalletAccount savedWalletAccount = walletAccountRepository.save(walletAccount);
        return toResponse(savedWalletAccount);
    }

    @Transactional(readOnly = true)
    public WalletAccountResponse getWalletAccount(String userId, Currency currency) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));

        WalletAccount walletAccount = walletAccountRepository.findByWalletIdAndCurrency(wallet.getId(), currency)
                .orElseThrow(() -> new WalletAccountNotFoundException(userId, currency));

        return toResponse(walletAccount);
    }

    private WalletAccountResponse toResponse(WalletAccount walletAccount) {
        return new WalletAccountResponse(
                walletAccount.getId(),
                walletAccount.getCurrency(),
                walletAccount.getBalance(),
                walletAccount.getCreatedAt());
    }
}
