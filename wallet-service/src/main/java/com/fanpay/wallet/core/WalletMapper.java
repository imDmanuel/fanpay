package com.fanpay.wallet.core;

import org.mapstruct.Mapper;

import com.fanpay.wallet.account.WalletAccountMapper;
import com.fanpay.wallet.core.dto.WalletResponse;

@Mapper(componentModel = "spring", uses = WalletAccountMapper.class)
public interface WalletMapper {
    WalletResponse toResponse(Wallet wallet);
}
