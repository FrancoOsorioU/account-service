package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.dto.CheckCustomerDebtEvent;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.port.CreditDebtValidationPort;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@AllArgsConstructor
public class OverdueDebtValidator implements AccountValidator {

    private final CreditDebtValidationPort creditDebtValidationPort;

    @Override
    public Mono<Void> validate(AccountRequest request) {
        String correlationId = UUID.randomUUID().toString();

        CheckCustomerDebtEvent debtEvent = CheckCustomerDebtEvent.builder()
                .correlationId(correlationId)
                .customerId(request.getCustomerId())
                .build();

        return RxJava3Adapter.singleToMono(
                creditDebtValidationPort.validateDebt(correlationId, debtEvent)
        ).flatMap(debtResponse -> {
            if (!Boolean.TRUE.equals(debtResponse.getSuccess())) {
                return Mono.error(new BusinessRuleException(debtResponse.getMessage()));
            }

            if (Boolean.TRUE.equals(debtResponse.getHasExpiredDebt())) {
                return Mono.error(new BusinessRuleException("Cliente posee deuda vencida"));
            }

            return Mono.empty();
        });
    }
}
