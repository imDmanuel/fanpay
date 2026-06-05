package com.fanpay.transaction.client;

import com.fanpay.transaction.client.dto.CreditDebitRequest;
import com.fanpay.transaction.client.dto.OperationResponse;
import com.fanpay.transaction.common.Currency;
import com.fanpay.transaction.common.exceptions.ServiceUnavailableException;
import com.fanpay.transaction.core.dto.WalletAccountResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class WalletClientFallbackFactory implements FallbackFactory<WalletClient> {

  @Override
  public WalletClient create(Throwable cause) {
    return new WalletClient() {
      @Override
      public WalletAccountResponse getAccountByUserIdAndCurrency(UUID userId, Currency currency) {
        FeignClientErrors.rethrowClientErrors(cause);
        throw unavailable(cause);
      }

      @Override
      public OperationResponse debitAccount(UUID accountId, CreditDebitRequest request) {
        FeignClientErrors.rethrowClientErrors(cause);
        throw unavailable(cause);
      }

      @Override
      public OperationResponse creditAccount(UUID accountId, CreditDebitRequest request) {
        FeignClientErrors.rethrowClientErrors(cause);
        throw unavailable(cause);
      }
    };
  }

  private static ServiceUnavailableException unavailable(Throwable cause) {
    return new ServiceUnavailableException("Wallet service is currently unavailable", cause);
  }
}
