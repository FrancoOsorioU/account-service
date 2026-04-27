package emeal.nttdata.accountservice.adapter;

import emeal.nttdata.accountservice.dto.CheckCustomerDebtEvent;
import emeal.nttdata.accountservice.dto.CreditDebtResponse;
import emeal.nttdata.accountservice.kafka.producer.CreditDebtProducer;
import emeal.nttdata.accountservice.port.CreditDebtValidationPort;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KafkaCreditDebtValidationAdapter implements CreditDebtValidationPort {

    private final CreditDebtProducer producer;

    @Override
    public Single<CreditDebtResponse> validateDebt(String correlationId, CheckCustomerDebtEvent event) {
        return producer.requestDebtValidation(correlationId, event);
    }
}
