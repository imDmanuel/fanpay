package com.fanpay.wallet.core.dto;

import java.time.Instant;
import java.util.List;

import com.fanpay.wallet.account.dto.WalletAccountResponse;
import com.fanpay.wallet.common.WalletStatus;

public record WalletResponse(
        String id,
        String userId,
        WalletStatus status,
        Instant createdAt,
        List<WalletAccountResponse> accounts) {
}
