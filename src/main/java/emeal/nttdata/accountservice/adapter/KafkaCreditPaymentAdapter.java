package emeal.nttdata.accountservice.adapter;

import emeal.nttdata.accountservice.dto.ThirdPartyCreditPaymentEvent;
import emeal.nttdata.accountservice.kafka.producer.CreditPaymentProducer;
import emeal.nttdata.accountservice.port.CreditPaymentPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class KafkaCreditPaymentAdapter implements CreditPaymentPort {

    private final CreditPaymentProducer producer;

    @Override
    public Mono<Void> requestPayment(ThirdPartyCreditPaymentEvent event) {
        return producer.sendCreditPaymentRequest(event);
    }
}
