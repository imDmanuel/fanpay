package com.fanpay.transaction.config;

import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class FeignInfrastructureFailurePredicateTest {

  private final FeignInfrastructureFailurePredicate predicate = new FeignInfrastructureFailurePredicate();

  @Test
  void recordsConnectionErrors() {
    assertThat(predicate.test(new FeignException.InternalServerError("down", mockRequest(), null, null))).isTrue();
    assertThat(predicate.test(new FeignException.ServiceUnavailable("down", mockRequest(), null, null))).isTrue();
  }

  @Test
  void ignoresClientErrors() {
    assertThat(predicate.test(new FeignException.UnprocessableEntity("insufficient funds", mockRequest(), null, null)))
        .isFalse();
    assertThat(predicate.test(new FeignException.NotFound("missing", mockRequest(), null, null))).isFalse();
    assertThat(predicate.test(new FeignException.BadRequest("bad", mockRequest(), null, null))).isFalse();
  }

  @Test
  void ignoresClientErrorsWrappedInCauseChain() {
    RuntimeException wrapped = new RuntimeException(
        new FeignException.UnprocessableEntity("insufficient funds", mockRequest(), null, null));
    assertThat(predicate.test(wrapped)).isFalse();
  }

  private static Request mockRequest() {
    return Request.create(
        Request.HttpMethod.GET,
        "http://localhost/test",
        Collections.emptyMap(),
        null,
        StandardCharsets.UTF_8,
        new RequestTemplate());
  }
}
