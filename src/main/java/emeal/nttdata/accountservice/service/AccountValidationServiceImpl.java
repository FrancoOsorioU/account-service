package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.model.AccountRequest;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@AllArgsConstructor
public class AccountValidationServiceImpl implements AccountValidationService {

    private final OverdueDebtValidator overdueDebtValidator;
    private final CreditCardValidator creditCardValidator;
    private final AccountBusinessRuleValidator businessRuleValidator;

    @Override
    public Mono<Void> validate(AccountRequest request) {
        return overdueDebtValidator.validate(request)
                .then(creditCardValidator.validate(request))
                .then(businessRuleValidator.validate(request));
    }
}
