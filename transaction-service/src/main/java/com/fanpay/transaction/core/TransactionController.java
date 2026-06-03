package com.fanpay.transaction.core;

import java.util.UUID;

import com.fanpay.transaction.deposit.DepositService;
import com.fanpay.transaction.deposit.dto.DepositRequest;
import com.fanpay.transaction.transfer.TransferService;
import com.fanpay.transaction.transfer.dto.TransferRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fanpay.transaction.core.dto.PaginatedResponse;
import com.fanpay.transaction.core.dto.TransactionResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {
    private final TransactionService transactionService;
    public final TransferService transferService;
    public final DepositService depositService;

    @GetMapping("/{transactionId}")
    public ResponseEntity<TransactionResponse> getUserTransaction(@RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID transactionId) {
        return ResponseEntity.ok(transactionService.getUserTransaction(userId, transactionId));
    }

    @GetMapping
    public ResponseEntity<PaginatedResponse<TransactionResponse>> getUserTransactions(
            @RequestHeader("X-User-Id") UUID userId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by("createdAt").descending()
                : Sort.by("createdAt").ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        return ResponseEntity.ok(transactionService.getUserTransactions(userId, pageable));
    }

    @PostMapping("/transfers")
    public ResponseEntity<TransactionResponse> initiateTransferV2(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody TransferRequest request) {
        return ResponseEntity.ok(transferService.initiateTransfer(userId, request));
    }

    @PostMapping("/deposits")
    public ResponseEntity<TransactionResponse> deposit(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody DepositRequest request) {
        return ResponseEntity.ok(depositService.deposit(userId, request));

    }

}
