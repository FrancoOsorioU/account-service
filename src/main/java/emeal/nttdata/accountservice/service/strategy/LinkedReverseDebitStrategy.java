package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.enumType.LinkedAccountOperationType;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class LinkedReverseDebitStrategy implements LinkedDebitCardOperationStrategy {

    @Override
    public LinkedAccountOperationType supports() {
        return LinkedAccountOperationType.REVERSE_DEBIT;
    }

    @Override
    public Mono<Void> apply(AccountDocument account, double amount) {
        double currentBalance = account.getBalance() != null ? account.getBalance() : 0.0;
        account.setBalance(currentBalance + amount);
        return Mono.empty();
    }
}
