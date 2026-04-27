package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.enumType.LinkedAccountOperationType;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class LinkedDebitStrategy implements LinkedDebitCardOperationStrategy {

    @Override
    public LinkedAccountOperationType supports() {
        return LinkedAccountOperationType.DEBIT;
    }

    @Override
    public Mono<Void> apply(AccountDocument account, double amount) {
        double currentBalance = account.getBalance() != null ? account.getBalance() : 0.0;

        if (currentBalance < amount) {
            return Mono.error(new BusinessRuleException("Insufficient balance for debit operation"));
        }

        account.setBalance(currentBalance - amount);
        return Mono.empty();
    }
}
