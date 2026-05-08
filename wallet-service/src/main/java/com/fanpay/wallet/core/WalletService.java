package com.fanpay.wallet.core;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fanpay.wallet.account.WalletAccount;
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
    private final WalletMapper walletMapper;

    @Transactional
    public WalletResponse createWallet(UUID userId) {
        if (walletRepository.existsByUserId(userId)) {
            throw new WalletExistsException(userId);
        }

        Wallet wallet = Wallet.builder()
                .userId(userId)
                .status(WalletStatus.ACTIVE)
                .build();

        WalletAccount defaultWalletAccount = WalletAccount.builder()
                .currency(Currency.USD)
                .balance(BigDecimal.ZERO)
                .build();

        wallet.addAccount(defaultWalletAccount);

        Wallet savedWallet = walletRepository.saveAndFlush(wallet);
        return walletMapper.toResponse(savedWallet);
    }

    @Transactional(readOnly = true)
    public WalletResponse getUserWallet(UUID userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));

        return walletMapper.toResponse(wallet);
    }

}
