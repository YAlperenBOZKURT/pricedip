package com.pricedip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.pricedip.modules.product.domain.ProductStatus;
import com.pricedip.modules.extraction.infrastructure.SelectorRuleRepository;
import com.pricedip.modules.product.web.dto.HintRequest;
import com.pricedip.modules.product.web.dto.HintVerificationResponse;
import com.pricedip.modules.product.web.dto.PricePointResponse;
import com.pricedip.modules.product.web.dto.ProductResponse;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * End-to-end flow against real Postgres/RabbitMQ/Redis (Testcontainers) and a
 * local mock web server standing in for shop pages:
 *
 *   add product → immediate check through the queue → history recorded
 *   unreadable page → NEEDS_HINT → user hint verified → learned rule stored → healed
 *
 * Skipped automatically when no Docker daemon is reachable (runs in CI).
 */
@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "pricedip.domain-rate-limit-seconds=1") // both fake shops share the localhost domain
@EnabledIf("com.pricedip.AddCheckHistoryFlowTest#dockerAvailable")
class AddCheckHistoryFlowTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    @ServiceConnection
    static final RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3.13-alpine");

    @Container
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

    static MockWebServer shop;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    SelectorRuleRepository selectorRuleRepository;

    static boolean dockerAvailable() {
        return DockerClientFactory.instance().isDockerAvailable();
    }

    @BeforeAll
    static void startShop() throws IOException {
        shop = new MockWebServer();
        shop.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                String fixture = switch (String.valueOf(request.getPath())) {
                    case "/product/headphones" -> "jsonld-simple.html";
                    case "/product/obscure" -> "custom-selector.html";
                    default -> null;
                };
                if (fixture == null) {
                    return new MockResponse().setResponseCode(404);
                }
                return new MockResponse()
                        .setResponseCode(200)
                        .addHeader("Content-Type", "text/html; charset=utf-8")
                        .setBody(loadFixture(fixture));
            }
        });
        shop.start();
    }

    @AfterAll
    static void stopShop() throws IOException {
        shop.shutdown();
    }

    @Test
    void addProductThenQueuedCheckRecordsHistory() {
        String url = shop.url("/product/headphones").toString();

        ResponseEntity<ProductResponse> created =
                rest.postForEntity("/api/products", Map.of("url", url), ProductResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        Long id = created.getBody().id();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            PricePointResponse[] history =
                    rest.getForObject("/api/products/{id}/history", PricePointResponse[].class, id);
            assertThat(history).isNotEmpty();
            assertThat(history[0].price()).isEqualByComparingTo(new BigDecimal("129.99"));
            assertThat(history[0].inStock()).isTrue();
        });

        ProductResponse product = detail(id).product();
        assertThat(product.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(product.currency()).isEqualTo("USD");
        assertThat(product.currentPrice()).isEqualByComparingTo(new BigDecimal("129.99"));

        // adding the same URL again dedups instead of double-tracking
        ResponseEntity<ProductResponse> duplicate =
                rest.postForEntity("/api/products", Map.of("url", url), ProductResponse.class);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(duplicate.getBody().id()).isEqualTo(id);

        // the target price can be changed after creation, without losing history
        ResponseEntity<ProductResponse> patched = rest.exchange(
                "/api/products/{id}", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("targetPrice", "199.90"), jsonHeaders()),
                ProductResponse.class, id);
        assertThat(patched.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(patched.getBody().targetPrice()).isEqualByComparingTo(new BigDecimal("199.90"));
        assertThat(detail(id).product().targetPrice()).isEqualByComparingTo(new BigDecimal("199.90"));
        assertThat(rest.getForObject("/api/products/{id}/history", PricePointResponse[].class, id))
                .as("changing the target must not delete price history")
                .isNotEmpty();

        // ...and cleared again with the explicit flag
        ResponseEntity<ProductResponse> cleared = rest.exchange(
                "/api/products/{id}", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("clearTargetPrice", true), jsonHeaders()),
                ProductResponse.class, id);
        assertThat(cleared.getBody().targetPrice()).isNull();
    }

    private static HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @Test
    void unreadablePageBecomesNeedsHintAndLearnedRuleHealsIt() {
        String url = shop.url("/product/obscure").toString();

        ResponseEntity<ProductResponse> created =
                rest.postForEntity("/api/products", Map.of("url", url), ProductResponse.class);
        Long id = created.getBody().id();
        String domain = created.getBody().domain();

        // no extractor can read this page and no rule exists yet → NEEDS_HINT
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(detail(id).product().status()).isEqualTo(ProductStatus.NEEDS_HINT));

        // the user supplies a selector; verification fetch must return the real price
        HintVerificationResponse verification = rest.postForObject(
                "/api/products/{id}/hint",
                new HintRequest("[data-testid=current-amount]", "Now only ([\\d.,]+)"),
                HintVerificationResponse.class, id);
        assertThat(verification.extractedPrice()).isEqualByComparingTo(new BigDecimal("749.00"));
        assertThat(verification.ruleStored()).isTrue();
        assertThat(selectorRuleRepository.findByDomain(domain)).isPresent();

        // the stored rule now heals the product on the automatic re-check
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            PricePointResponse[] history =
                    rest.getForObject("/api/products/{id}/history", PricePointResponse[].class, id);
            assertThat(history).isNotEmpty();
            assertThat(history[0].price()).isEqualByComparingTo(new BigDecimal("749.00"));
        });
    }

    private ProductDetailHolder detail(Long id) {
        return rest.getForObject("/api/products/{id}", ProductDetailHolder.class, id);
    }

    /** Mirror of ProductDetailResponse for deserialization. */
    record ProductDetailHolder(ProductResponse product, PricePointResponse[] history) {
    }

    private static String loadFixture(String name) {
        try (InputStream in = AddCheckHistoryFlowTest.class.getResourceAsStream("/fixtures/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Missing fixture " + name, e);
        }
    }
}
