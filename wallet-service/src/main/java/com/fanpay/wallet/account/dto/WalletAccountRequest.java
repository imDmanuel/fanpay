package com.fanpay.wallet.account.dto;

import com.fanpay.wallet.common.Currency;

import jakarta.validation.constraints.NotNull;

public record WalletAccountRequest(
        @NotNull Currency currency) {

}
