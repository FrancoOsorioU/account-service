package emeal.nttdata.accountservice.adapter;

import emeal.nttdata.accountservice.kafka.consumer.CreditCardCheckConsumer;
import emeal.nttdata.accountservice.kafka.producer.CreditCardCheckProducer;
import emeal.nttdata.accountservice.port.CreditCardValidationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class KafkaCreditCardValidationAdapter implements CreditCardValidationPort {

    private final CreditCardCheckProducer producer;
    private final CreditCardCheckConsumer consumer;

    @Override
    public Mono<Boolean> hasActiveCreditCard(String correlationId, String customerId) {
        return producer.sendCheckRequest(correlationId, customerId)
                .then(consumer.waitForResponse(correlationId));
    }
}
