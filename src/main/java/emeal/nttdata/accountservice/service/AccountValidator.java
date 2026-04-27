package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.model.AccountRequest;
import reactor.core.publisher.Mono;

public interface AccountValidator {
    Mono<Void> validate(AccountRequest request);
}
