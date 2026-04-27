package emeal.nttdata.accountservice.adapter;

import emeal.nttdata.accountservice.dto.TransactionRequest;
import emeal.nttdata.accountservice.kafka.producer.SaveTransactionProducer;
import emeal.nttdata.accountservice.port.TransactionPublisherPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class KafkaTransactionPublisherAdapter implements TransactionPublisherPort {

    private final SaveTransactionProducer producer;

    @Override
    public Mono<Void> publish(TransactionRequest event) {
        return producer.send(event);
    }
}
