package com.fanpay.wallet.account;

import org.mapstruct.Mapper;

import com.fanpay.wallet.account.dto.WalletAccountResponse;

@Mapper(componentModel = "spring")
public interface WalletAccountMapper {
    WalletAccountResponse toResponse(WalletAccount walletAccount);
}
