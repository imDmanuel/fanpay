package com.fanpay.transaction.client;

import com.fanpay.transaction.client.dto.UserProfileResponse;
import com.fanpay.transaction.common.exceptions.ServiceUnavailableException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class IdentityClientFallbackFactory implements FallbackFactory<IdentityClient> {

  @Override
  public IdentityClient create(Throwable cause) {
    return userId -> {
      FeignClientErrors.rethrowClientErrors(cause);
      throw new ServiceUnavailableException("Identity service unavailable", cause);
    };
  }
}
