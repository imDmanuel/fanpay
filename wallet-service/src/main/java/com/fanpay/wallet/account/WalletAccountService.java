package com.fanpay.wallet.account;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fanpay.wallet.account.dto.WalletAccountResponse;
import com.fanpay.wallet.account.exceptions.InsufficientFundsException;
import com.fanpay.wallet.account.exceptions.WalletAccountExistsException;
import com.fanpay.wallet.account.exceptions.WalletAccountNotFoundException;
import com.fanpay.wallet.common.Currency;
import com.fanpay.wallet.core.Wallet;
import com.fanpay.wallet.core.WalletRepository;
import com.fanpay.wallet.core.exceptions.WalletNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletAccountService {
        private final WalletRepository walletRepository;
        private final WalletAccountRepository walletAccountRepository;
        private final WalletAccountMapper walletAccountMapper;

        @Transactional
        public WalletAccountResponse createWalletAccount(UUID userId, Currency currency) {
                log.info("Creating wallet account for userId={} currency={}", userId, currency);
                Wallet wallet = walletRepository.findByUserId(userId)
                                .orElseThrow(() -> new WalletNotFoundException(userId));

                if (walletAccountRepository.existsByWalletIdAndCurrency(wallet.getId(), currency)) {
                        log.info("Wallet account creation rejected because account already exists for userId={} currency={}",
                                        userId,
                                        currency);
                        throw new WalletAccountExistsException(wallet.getId(), currency);
                }

                WalletAccount walletAccount = WalletAccount.builder()
                                .wallet(wallet)
                                .currency(currency)
                                .balance(BigDecimal.ZERO)
                                .build();

                WalletAccount savedWalletAccount = walletAccountRepository.saveAndFlush(walletAccount);
                log.info("Wallet account created successfully with accountId={} for userId={} currency={}",
                                savedWalletAccount.getId(), userId, currency);
                return walletAccountMapper.toResponse(savedWalletAccount);
        }

        @Transactional(readOnly = true)
        public WalletAccountResponse getWalletAccount(UUID userId, Currency currency) {
                log.info("Fetching wallet account for userId={} currency={}", userId, currency);
                Wallet wallet = walletRepository.findByUserId(userId)
                                .orElseThrow(() -> new WalletNotFoundException(userId));

                WalletAccount walletAccount = walletAccountRepository
                                .findByWalletIdAndCurrency(wallet.getId(), currency)
                                .orElseThrow(() -> new WalletAccountNotFoundException(userId, currency));

                log.info("Wallet account fetched successfully with accountId={} for userId={} currency={}",
                                walletAccount.getId(), userId, currency);
                return walletAccountMapper.toResponse(walletAccount);
        }

        @Transactional()
        public void creditAccount(UUID accountId, BigDecimal amount) {
                int rowsAffected = walletAccountRepository.creditBalance(accountId, amount);

                if (rowsAffected == 0) {
                        log.info("Wallet account with ID accountId={} not found", accountId);
                        throw new WalletAccountNotFoundException(accountId);

                }

        }

        @Transactional()
        public void debitAccount(UUID accountId, BigDecimal amount) {
                int rowsAffected = walletAccountRepository.debitBalance(accountId, amount);

                if (rowsAffected == 0) {
                        log.info("Insufficient funds for accountId={} to send amount={}", accountId, amount);
                        throw new InsufficientFundsException();
                }

        }
}
