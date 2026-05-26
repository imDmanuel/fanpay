package com.fanpay.wallet.core;

import com.fanpay.wallet.account.WalletAccountService;
import org.springframework.web.bind.annotation.RestController;

import com.fanpay.wallet.account.dto.WalletAccountRequest;
import com.fanpay.wallet.account.dto.WalletAccountResponse;
import com.fanpay.wallet.common.Currency;
import com.fanpay.wallet.core.dto.CreditDebitRequest;
import com.fanpay.wallet.core.dto.OperationResponse;
import com.fanpay.wallet.core.dto.WalletResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
@Slf4j
public class WalletController {

	private final WalletAccountService walletAccountService;
	private final WalletService walletService;

	@GetMapping
	public ResponseEntity<WalletResponse> getUserWallet(@RequestHeader(name = "X-User-Id") UUID userId) {
		log.info("Received get wallet request for userId={}", userId);
		return ResponseEntity.status(HttpStatus.OK)
				.body(walletService.getUserWallet(userId));
	}

	@PostMapping("/accounts")
	public ResponseEntity<WalletAccountResponse> createWalletAccount(@RequestHeader("X-User-Id") UUID userId,
			@Valid @RequestBody WalletAccountRequest request) {
		log.info("Received create wallet account request for userId={} currency={}", userId, request.currency());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(walletAccountService
						.createWalletAccount(userId, request.currency()));
	}

	@PostMapping
	public ResponseEntity<WalletResponse> createWallet(@RequestHeader("X-User-Id") UUID userId) {
		log.info("Received create wallet request for userId={}", userId);
		return ResponseEntity.status(HttpStatus.CREATED).body(walletService.createWallet(userId));

	}

	@GetMapping("/internal/accounts")
	public ResponseEntity<WalletAccountResponse> getAccountByUserIdAndCurrency(
			@RequestHeader("X-User-Id") UUID userId,
			@RequestHeader Currency currency) {
		return ResponseEntity.ok(walletAccountService.getWalletAccount(userId, currency));
	}

	@PostMapping("/internal/accounts/{accountId}/credit")
	public ResponseEntity<OperationResponse> creditAccount(
			@PathVariable UUID accountId,
			@Valid @RequestBody CreditDebitRequest request) {
		walletAccountService.creditAccount(accountId, request.amount());
		return ResponseEntity.accepted().body(new OperationResponse("Account credited successfully"));
	}

	@PostMapping("/internal/accounts/{accountId}/debit")
	public ResponseEntity<OperationResponse> debitAccount(
			@PathVariable UUID accountId,
			@Valid @RequestBody CreditDebitRequest request) {

		walletAccountService.debitAccount(accountId, request.amount());
		return ResponseEntity.accepted().body(new OperationResponse("Account debited successfully"));
	}
}
