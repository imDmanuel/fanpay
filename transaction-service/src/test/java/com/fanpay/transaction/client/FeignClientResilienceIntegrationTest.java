package com.fanpay.transaction.client;

import com.fanpay.transaction.common.exceptions.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.github.tomakehurst.wiremock.WireMockServer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static com.github.tomakehurst.wiremock.http.Fault.CONNECTION_RESET_BY_PEER;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.POST;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
class FeignClientResilienceIntegrationTest {

  private static final UUID ACCOUNT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

  static WireMockServer wireMock;

  @Container
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {
    if (wireMock == null || !wireMock.isRunning()) {
      wireMock = new WireMockServer(wireMockConfig().dynamicPort());
      wireMock.start();
    }
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("fanpay.services.wallet-url", wireMock::baseUrl);
    registry.add("fanpay.services.identity-url", wireMock::baseUrl);
  }

  @AfterAll
  static void stopWireMock() {
    if (wireMock != null) {
      wireMock.stop();
    }
  }

  @Autowired
  private TestRestTemplate restTemplate;

  @Autowired
  private CircuitBreakerRegistry circuitBreakerRegistry;

  @Autowired
  private IdentityClient identityClient;

  @BeforeEach
  void resetState() {
    wireMock.resetAll();
    circuitBreakerRegistry.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
  }

  @Test
  void depositOpensWalletCircuitWhenServiceUnavailable() {
    stubWalletConnectionFailure();

    UUID userId = UUID.randomUUID();
    for (int i = 0; i < 5; i++) {
      ResponseEntity<String> response = deposit(userId, "cb-deposit-" + i);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    assertThat(circuitBreakerRegistry.circuitBreaker("wallet-service").getState())
        .isEqualTo(CircuitBreaker.State.OPEN);

    ResponseEntity<String> shortCircuited = deposit(userId, "cb-deposit-open");
    assertThat(shortCircuited.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
  }

  @Test
  void transferReturns503WhenWalletUnavailable() {
    stubWalletConnectionFailure();

    UUID senderId = UUID.randomUUID();
    UUID receiverId = UUID.randomUUID();
    ResponseEntity<String> response = transfer(senderId, receiverId, "cb-transfer-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
  }

  @Test
  void walletCircuitRecoversAfterHalfOpenProbe() throws InterruptedException {
    stubWalletConnectionFailure();
    UUID userId = UUID.randomUUID();
    for (int i = 0; i < 5; i++) {
      deposit(userId, "cb-recover-fail-" + i);
    }
    assertThat(circuitBreakerRegistry.circuitBreaker("wallet-service").getState())
        .isEqualTo(CircuitBreaker.State.OPEN);

    stubWalletHappyPath();
    Thread.sleep(2_500);

    ResponseEntity<String> response = deposit(userId, "cb-recover-success");
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(circuitBreakerRegistry.circuitBreaker("wallet-service").getState())
        .isEqualTo(CircuitBreaker.State.CLOSED);
  }

  @Test
  void walletBusinessClientErrorsDoNotOpenCircuit() {
    stubWalletHappyPath();
    wireMock.stubFor(post(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/debit"))
        .atPriority(1)
        .willReturn(aResponse()
            .withStatus(422)
            .withHeader("Content-Type", "application/json")
            .withBody("{\"message\":\"Insufficient funds to perform this action.\"}")));

    UUID senderId = UUID.randomUUID();
    UUID receiverId = UUID.randomUUID();
    for (int i = 0; i < 8; i++) {
      ResponseEntity<String> response = transfer(senderId, receiverId, "cb-422-" + i);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
      assertThat(response.getBody()).contains("Insufficient funds");
    }

    assertThat(circuitBreakerRegistry.circuitBreaker("wallet-service").getState())
        .isEqualTo(CircuitBreaker.State.CLOSED);
  }

  @Test
  void walletBulkheadDoesNotBreakHappyPath() {
    stubWalletHappyPath();

    UUID userId = UUID.randomUUID();
    ResponseEntity<String> response = deposit(userId, "bulkhead-happy-1");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
  }

  @Test
  void walletBulkheadRejectsWhenSaturated() {
    stubWalletHappyPathWithSlowAccountLookup();

    UUID userId = UUID.randomUUID();
    ExecutorService executor = Executors.newFixedThreadPool(3);
    try {
      List<CompletableFuture<ResponseEntity<String>>> futures = new ArrayList<>();
      for (int i = 0; i < 3; i++) {
        String idempotencyKey = "bulkhead-saturated-" + i;
        futures.add(CompletableFuture.supplyAsync(() -> deposit(userId, idempotencyKey), executor));
      }

      CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();

      long serviceUnavailableCount = futures.stream()
          .map(CompletableFuture::join)
          .filter(response -> response.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE)
          .count();

      assertThat(serviceUnavailableCount).isGreaterThanOrEqualTo(1);
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  void identityCircuitOpensWhenServiceUnavailable() {
    wireMock.stubFor(get(urlPathMatching("/api/v1/internal/users/.*"))
        .willReturn(aResponse().withFault(CONNECTION_RESET_BY_PEER)));

    for (int i = 0; i < 5; i++) {
      assertThatThrownBy(() -> identityClient.getUser(UUID.randomUUID()))
          .isInstanceOf(ServiceUnavailableException.class);
    }

    assertThat(circuitBreakerRegistry.circuitBreaker("identity-service").getState())
        .isEqualTo(CircuitBreaker.State.OPEN);
  }

  @Test
  void walletGetRetriesThenSucceeds() {
    stubIdentityHappyPath();
    stubWalletAccountGetRetriesThenSucceeds();
    wireMock.stubFor(post(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/credit"))
        .willReturn(okJson("{\"message\":\"credited\"}")));

    UUID userId = UUID.randomUUID();
    ResponseEntity<String> response = deposit(userId, "retry-get-success");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    verify(3, getRequestedFor(urlPathEqualTo("/api/v1/wallet/internal/accounts")));
    verify(1, postRequestedFor(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/credit")));
  }

  @Test
  void walletPostDoesNotRetry() {
    stubIdentityHappyPath();
    stubWalletAccountHappyPath();
    wireMock.stubFor(post(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/credit"))
        .willReturn(aResponse().withFault(CONNECTION_RESET_BY_PEER)));

    UUID userId = UUID.randomUUID();
    ResponseEntity<String> response = deposit(userId, "retry-post-no-retry");

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    verify(1, getRequestedFor(urlPathEqualTo("/api/v1/wallet/internal/accounts")));
    verify(1, postRequestedFor(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/credit")));
  }

  @Test
  void identityGetRetriesThenSucceeds() {
    stubIdentityGetRetriesThenSucceeds();

    assertThat(identityClient.getUser(UUID.randomUUID()).email()).isEqualTo("test@example.com");
    verify(3, getRequestedFor(urlPathMatching("/api/v1/internal/users/.*")));
  }

  @Test
  void retryRecordsMultipleFailuresPerLogicalCallOnCircuitBreaker() {
    stubWalletConnectionFailure();

    UUID userId = UUID.randomUUID();
    for (int i = 0; i < 5; i++) {
      ResponseEntity<String> response = deposit(userId, "cb-retry-count-" + i);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    CircuitBreaker walletCircuit = circuitBreakerRegistry.circuitBreaker("wallet-service");
    // Each deposit retries GET up to 3 times; each attempt passes through the circuit breaker.
    assertThat(walletCircuit.getMetrics().getNumberOfFailedCalls()).isGreaterThanOrEqualTo(5);
    assertThat(walletCircuit.getState()).isEqualTo(CircuitBreaker.State.OPEN);
  }

  private void stubWalletConnectionFailure() {
    wireMock.stubFor(get(urlPathEqualTo("/api/v1/wallet/internal/accounts"))
        .willReturn(aResponse().withFault(CONNECTION_RESET_BY_PEER)));
  }

  private void stubWalletAccountHappyPath() {
    String accountBody = """
        {
          "id": "%s",
          "currency": "USD",
          "balance": 100.00,
          "createdAt": "2026-01-01T00:00:00Z"
        }
        """.formatted(ACCOUNT_ID);

    wireMock.stubFor(get(urlPathEqualTo("/api/v1/wallet/internal/accounts"))
        .willReturn(okJson(accountBody)));
  }

  private void stubWalletAccountGetRetriesThenSucceeds() {
    String accountBody = """
        {
          "id": "%s",
          "currency": "USD",
          "balance": 100.00,
          "createdAt": "2026-01-01T00:00:00Z"
        }
        """.formatted(ACCOUNT_ID);

    String scenario = "wallet-account-get";
    wireMock.stubFor(get(urlPathEqualTo("/api/v1/wallet/internal/accounts"))
        .inScenario(scenario)
        .whenScenarioStateIs(STARTED)
        .willSetStateTo("second")
        .willReturn(aResponse().withFault(CONNECTION_RESET_BY_PEER)));
    wireMock.stubFor(get(urlPathEqualTo("/api/v1/wallet/internal/accounts"))
        .inScenario(scenario)
        .whenScenarioStateIs("second")
        .willSetStateTo("third")
        .willReturn(aResponse().withFault(CONNECTION_RESET_BY_PEER)));
    wireMock.stubFor(get(urlPathEqualTo("/api/v1/wallet/internal/accounts"))
        .inScenario(scenario)
        .whenScenarioStateIs("third")
        .willReturn(okJson(accountBody)));
  }

  private void stubIdentityGetRetriesThenSucceeds() {
    String userBody = """
        {
          "userId": "22222222-2222-2222-2222-222222222222",
          "email": "test@example.com",
          "fullName": "Test User"
        }
        """;

    String scenario = "identity-get";
    wireMock.stubFor(get(urlPathMatching("/api/v1/internal/users/.*"))
        .inScenario(scenario)
        .whenScenarioStateIs(STARTED)
        .willSetStateTo("second")
        .willReturn(aResponse().withFault(CONNECTION_RESET_BY_PEER)));
    wireMock.stubFor(get(urlPathMatching("/api/v1/internal/users/.*"))
        .inScenario(scenario)
        .whenScenarioStateIs("second")
        .willSetStateTo("third")
        .willReturn(aResponse().withFault(CONNECTION_RESET_BY_PEER)));
    wireMock.stubFor(get(urlPathMatching("/api/v1/internal/users/.*"))
        .inScenario(scenario)
        .whenScenarioStateIs("third")
        .willReturn(okJson(userBody)));
  }

  private void stubIdentityHappyPath() {
    wireMock.stubFor(get(urlPathMatching("/api/v1/internal/users/.*"))
        .willReturn(okJson("""
            {
              "userId": "22222222-2222-2222-2222-222222222222",
              "email": "test@example.com",
              "fullName": "Test User"
            }
            """)));
  }

  private void stubWalletHappyPath() {
    stubIdentityHappyPath();
    stubWalletAccountHappyPath();
    wireMock.stubFor(post(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/credit"))
        .atPriority(2)
        .willReturn(okJson("{\"message\":\"credited\"}")));
    wireMock.stubFor(post(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/debit"))
        .atPriority(2)
        .willReturn(okJson("{\"message\":\"debited\"}")));
  }

  private void stubWalletHappyPathWithSlowAccountLookup() {
    stubIdentityHappyPath();

    String accountBody = """
        {
          "id": "%s",
          "currency": "USD",
          "balance": 100.00,
          "createdAt": "2026-01-01T00:00:00Z"
        }
        """.formatted(ACCOUNT_ID);

    wireMock.stubFor(get(urlPathEqualTo("/api/v1/wallet/internal/accounts"))
        .willReturn(aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(accountBody)
            .withFixedDelay(2_000)));
    wireMock.stubFor(post(urlPathMatching("/api/v1/wallet/internal/accounts/[^/]+/credit"))
        .atPriority(2)
        .willReturn(okJson("{\"message\":\"credited\"}")));
  }

  private ResponseEntity<String> deposit(UUID userId, String idempotencyKey) {
    String body = """
        {"currency":"USD","amount":10,"idempotencyKey":"%s"}
        """.formatted(idempotencyKey);
    return restTemplate.exchange(
        "/api/v1/transactions/deposits",
        POST,
        jsonEntity(userId, body),
        String.class);
  }

  private ResponseEntity<String> transfer(UUID senderId, UUID receiverId, String idempotencyKey) {
    String body = """
        {
          "receiverUserId":"%s",
          "currency":"USD",
          "amount":5,
          "idempotencyKey":"%s",
          "description":"cb-test"
        }
        """.formatted(receiverId, idempotencyKey);
    return restTemplate.exchange(
        "/api/v1/transactions/transfers",
        POST,
        jsonEntity(senderId, body),
        String.class);
  }

  private static HttpEntity<String> jsonEntity(UUID userId, String body) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    headers.set("X-User-Id", userId.toString());
    return new HttpEntity<>(body, headers);
  }
}
