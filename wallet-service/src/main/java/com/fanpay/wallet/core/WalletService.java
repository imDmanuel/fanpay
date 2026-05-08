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
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletMapper walletMapper;

    @Transactional
    public WalletResponse createWallet(UUID userId) {
        log.info("Creating wallet for userId={}", userId);
        if (walletRepository.existsByUserId(userId)) {
            log.info("Wallet creation rejected because wallet already exists for userId={}", userId);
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
        log.info("Wallet created successfully with walletId={} for userId={}", savedWallet.getId(), userId);
        return walletMapper.toResponse(savedWallet);
    }

    @Transactional(readOnly = true)
    public WalletResponse getUserWallet(UUID userId) {
        log.info("Fetching wallet for userId={}", userId);
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));

        log.info("Wallet fetched successfully with walletId={} for userId={}", wallet.getId(), userId);
        return walletMapper.toResponse(wallet);
    }

}
