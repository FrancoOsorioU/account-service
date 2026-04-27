package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.exception.BaseException;
import emeal.nttdata.accountservice.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class ReactiveResilienceExecutor {

    static final String DEFAULT_CIRCUIT_BREAKER = "default";

    private final ReactiveCircuitBreaker circuitBreaker;
    private final String serviceName;

    public ReactiveResilienceExecutor(
            ReactiveResilience4JCircuitBreakerFactory circuitBreakerFactory,
            @Value("${spring.application.name:account-service}") String serviceName) {
        this.circuitBreaker = circuitBreakerFactory.create(DEFAULT_CIRCUIT_BREAKER);
        this.serviceName = serviceName;
    }

    public <T> Mono<T> runMono(Mono<T> publisher) {
        return circuitBreaker.run(
                publisher,
                this::mapFailure
        );
    }

    public <T> Flux<T> runFlux(Flux<T> publisher) {
        return circuitBreaker.run(
                publisher,
                this::mapFluxFailure
        );
    }

    private <T> Mono<T> mapFailure(Throwable throwable) {
        BaseException businessException = findBusinessException(throwable);
        if (businessException != null) {
            return Mono.error(businessException);
        }

        return Mono.error(new ServiceUnavailableException(serviceName));
    }

    private <T> Flux<T> mapFluxFailure(Throwable throwable) {
        BaseException businessException = findBusinessException(throwable);
        if (businessException != null) {
            return Flux.error(businessException);
        }

        return Flux.error(new ServiceUnavailableException(serviceName));
    }

    private BaseException findBusinessException(Throwable throwable) {
        if (throwable instanceof BaseException baseException) {
            return baseException;
        }

        Throwable cause = throwable.getCause();
        if (cause instanceof BaseException baseException) {
            return baseException;
        }

        return null;
    }
}
