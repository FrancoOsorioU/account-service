package emeal.nttdata.accountservice.port;

import reactor.core.publisher.Mono;

public interface CreditCardValidationPort {
    Mono<Boolean> hasActiveCreditCard(String correlationId, String customerId);
}
