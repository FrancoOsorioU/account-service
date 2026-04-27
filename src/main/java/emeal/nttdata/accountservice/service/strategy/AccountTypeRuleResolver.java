package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.exception.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class AccountTypeRuleResolver {

    private final List<AccountTypeRuleStrategy> strategies;

    public AccountTypeRuleStrategy resolve(String accountType) {
        return strategies.stream()
                .filter(strategy -> strategy.supports().equals(accountType))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("Unsupported account type: " + accountType));
    }
}
