package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.enumType.LinkedAccountOperationType;
import reactor.core.publisher.Mono;

public interface LinkedDebitCardOperationStrategy {
    LinkedAccountOperationType supports();
    Mono<Void> apply(AccountDocument account, double amount);
}
