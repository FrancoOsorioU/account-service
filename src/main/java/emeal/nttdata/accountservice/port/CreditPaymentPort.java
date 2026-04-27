package emeal.nttdata.accountservice.port;

import emeal.nttdata.accountservice.dto.ThirdPartyCreditPaymentEvent;
import reactor.core.publisher.Mono;

public interface CreditPaymentPort {
    Mono<Void> requestPayment(ThirdPartyCreditPaymentEvent event);
}
