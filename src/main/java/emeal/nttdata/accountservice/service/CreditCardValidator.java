package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.port.CreditCardValidationPort;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@AllArgsConstructor
public class CreditCardValidator implements AccountValidator {
    private final CreditCardValidationPort creditCardValidationPort;

    @Override
    public Mono<Void> validate(AccountRequest request) {
        if (!isVipOrPyme(request.getCustomerType().getValue())) {
            return Mono.empty();
        }

        String correlationId = UUID.randomUUID().toString();
        return creditCardValidationPort.hasActiveCreditCard(correlationId, request.getCustomerId())
                .flatMap(hasCard -> hasCard
                        ? Mono.empty()
                        : Mono.error(new BusinessRuleException(
                        "Cliente VIP/PYME debe tener tarjeta de crÃ©dito activa"))
                );
    }

    private boolean isVipOrPyme(String customerType) {
        return "PERSONAL_VIP".equals(customerType) ||
                "EMPRESARIAL_PYME".equals(customerType);
    }
}
