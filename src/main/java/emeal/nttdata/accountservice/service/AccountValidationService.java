package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.model.AccountRequest;
import reactor.core.publisher.Mono;

public interface AccountValidationService {
    Mono<Void> validate(AccountRequest request);
}
