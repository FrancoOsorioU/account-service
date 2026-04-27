package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.exception.ServiceUnavailableException;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.springboot3.circuitbreaker.autoconfigure.CircuitBreakerAutoConfiguration;
import io.github.resilience4j.springboot3.timelimiter.autoconfigure.TimeLimiterAutoConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JAutoConfiguration;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringJUnitConfig(classes = ReactiveResilienceExecutorTest.TestConfig.class)
@TestPropertySource(properties = {
        "spring.application.name=account-service",
        "resilience4j.circuitbreaker.instances.default.sliding-window-size=5",
        "resilience4j.circuitbreaker.instances.default.failure-rate-threshold=50",
        "resilience4j.circuitbreaker.instances.default.wait-duration-in-open-state=10s",
        "resilience4j.circuitbreaker.instances.default.permitted-number-of-calls-in-half-open-state=2",
        "resilience4j.timelimiter.instances.default.timeout-duration=2s"
})
class ReactiveResilienceExecutorTest {

    @Autowired
    private ReactiveResilienceExecutor reactiveResilienceExecutor;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @BeforeEach
    void resetCircuitBreaker() {
        circuitBreakerRegistry.circuitBreaker(ReactiveResilienceExecutor.DEFAULT_CIRCUIT_BREAKER).reset();
    }

    @Test
    void shouldReturnValueWhenOperationCompletesBeforeTimeout() {
        StepVerifier.create(reactiveResilienceExecutor.runMono(Mono.just("ok")))
                .expectNext("ok")
                .verifyComplete();
    }

    @Test
    void shouldFallbackWhenOperationExceedsTwoSeconds() {
        Instant startedAt = Instant.now();

        StepVerifier.create(
                        reactiveResilienceExecutor.runMono(
                                Mono.delay(Duration.ofSeconds(3)).thenReturn("late")
                        )
                )
                .expectError(ServiceUnavailableException.class)
                .verify();

        long elapsedMillis = Duration.between(startedAt, Instant.now()).toMillis();
        assertTrue(elapsedMillis >= 1900);
        assertTrue(elapsedMillis < 3500);
    }

    @Test
    void shouldPreserveBusinessErrors() {
        StepVerifier.create(
                        reactiveResilienceExecutor.runMono(
                                Mono.error(new BusinessRuleException("Cliente ya tiene cuenta"))
                        )
                )
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    void shouldOpenCircuitBreakerAfterConfiguredFailures() {
        AtomicInteger protectedInvocationCount = new AtomicInteger();

        for (int attempt = 0; attempt < 5; attempt++) {
            StepVerifier.create(
                            reactiveResilienceExecutor.runMono(
                                    Mono.error(new IllegalStateException("forced failure"))
                            )
                    )
                    .expectError(ServiceUnavailableException.class)
                    .verify();
        }

        StepVerifier.create(
                        reactiveResilienceExecutor.runMono(
                                Mono.defer(() -> {
                                    protectedInvocationCount.incrementAndGet();
                                    return Mono.just("should-not-run");
                                })
                        )
                )
                .expectError(ServiceUnavailableException.class)
                .verify();

        assertEquals(0, protectedInvocationCount.get());
    }

    @TestConfiguration(proxyBeanMethods = false)
    @ImportAutoConfiguration({
            ConfigurationPropertiesAutoConfiguration.class,
            CircuitBreakerAutoConfiguration.class,
            TimeLimiterAutoConfiguration.class,
            ReactiveResilience4JAutoConfiguration.class
    })
    static class TestConfig {

        @Bean
        ReactiveResilienceExecutor reactiveResilienceExecutor(
                ReactiveResilience4JCircuitBreakerFactory circuitBreakerFactory) {
            return new ReactiveResilienceExecutor(circuitBreakerFactory, "account-service");
        }
    }
}
