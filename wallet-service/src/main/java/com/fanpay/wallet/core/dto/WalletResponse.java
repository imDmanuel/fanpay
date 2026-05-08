package com.fanpay.wallet.core.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fanpay.wallet.account.dto.WalletAccountResponse;
import com.fanpay.wallet.common.WalletStatus;

public record WalletResponse(
                UUID id,
                UUID userId,
                WalletStatus status,
                Instant createdAt,
                List<WalletAccountResponse> accounts) {
}
