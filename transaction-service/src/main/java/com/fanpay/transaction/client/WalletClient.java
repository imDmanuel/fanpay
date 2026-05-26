package com.fanpay.transaction.client;

import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.fanpay.transaction.client.dto.CreditDebitRequest;
import com.fanpay.transaction.client.dto.OperationResponse;
import com.fanpay.transaction.common.Currency;
import com.fanpay.transaction.core.dto.WalletAccountResponse;

@FeignClient(name = "wallet-service", url = "http://localhost:8082")
public interface WalletClient {

        @GetMapping("/api/v1/wallet/internal/accounts")
        WalletAccountResponse getAccountByUserIdAndCurrency(
                        @RequestHeader("X-User-Id") UUID userId,
                        @RequestHeader Currency currency);

        @PostMapping("/api/v1/wallet/internal/accounts/{accountId}/debit")
        OperationResponse debitAccount(
                        @PathVariable UUID accountId,
                        @RequestBody CreditDebitRequest request);

        @PostMapping("/api/v1/wallet/internal/accounts/{accountId}/credit")
        OperationResponse creditAccount(
                        @PathVariable UUID accountId,
                        @RequestBody CreditDebitRequest request);

}
