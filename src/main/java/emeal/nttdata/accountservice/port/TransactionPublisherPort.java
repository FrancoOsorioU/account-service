package emeal.nttdata.accountservice.port;

import emeal.nttdata.accountservice.dto.TransactionRequest;
import reactor.core.publisher.Mono;

public interface TransactionPublisherPort {
    Mono<Void> publish(TransactionRequest event);
}
