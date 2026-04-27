package emeal.nttdata.accountservice.adapter;

import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.dto.FindCustomerByIdEvent;
import emeal.nttdata.accountservice.kafka.producer.CustomerValidationProducer;
import emeal.nttdata.accountservice.port.CustomerValidationPort;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KafkaCustomerValidationAdapter implements CustomerValidationPort {

    private final CustomerValidationProducer producer;

    @Override
    public Single<CustomerResponseEvent> validateCustomer(String correlationId, FindCustomerByIdEvent event) {
        return producer.requestCustomerValidation(correlationId, event);
    }
}
