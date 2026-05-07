package com.fanpay.wallet.core;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fanpay.wallet.account.WalletAccount;
import com.fanpay.wallet.account.WalletAccountRepository;
import com.fanpay.wallet.account.dto.WalletAccountResponse;
import com.fanpay.wallet.common.Currency;
import com.fanpay.wallet.common.WalletStatus;
import com.fanpay.wallet.core.dto.WalletResponse;
import com.fanpay.wallet.core.exceptions.WalletExistsException;
import com.fanpay.wallet.core.exceptions.WalletNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    @SuppressWarnings("unused")
    private final WalletAccountRepository walletAccountRepository;

    @Transactional
    public WalletResponse createWallet(String userId) {
        if (walletRepository.existsByUserId(userId)) {
            throw new WalletExistsException(userId);
        }

        Wallet wallet = Wallet.builder()
                .userId(userId)
                .status(WalletStatus.ACTIVE)
                .build();

        WalletAccount defaultWalletAccount = WalletAccount.builder()
                .wallet(wallet)
                .currency(Currency.USD)
                .balance(BigDecimal.ZERO)
                .build();

        wallet.getAccounts().add(defaultWalletAccount);

        Wallet savedWallet = walletRepository.save(wallet);
        return toResponse(savedWallet);
    }

    @Transactional(readOnly = true)
    public WalletResponse getWallet(String userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));

        return toResponse(wallet);
    }

    private WalletResponse toResponse(Wallet wallet) {
        List<WalletAccountResponse> accounts = wallet.getAccounts().stream()
                .map(this::toAccountResponse)
                .toList();

        return new WalletResponse(
                wallet.getId(),
                wallet.getUserId(),
                wallet.getStatus(),
                wallet.getCreatedAt(),
                accounts);
    }

    private WalletAccountResponse toAccountResponse(WalletAccount walletAccount) {
        return new WalletAccountResponse(
                walletAccount.getId(),
                walletAccount.getCurrency(),
                walletAccount.getBalance(),
                walletAccount.getCreatedAt());
    }
}
