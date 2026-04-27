package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.dto.enumType.LinkedAccountOperationType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class LinkedDebitCardOperationStrategyResolver {

    private final List<LinkedDebitCardOperationStrategy> strategies;

    public Optional<LinkedDebitCardOperationStrategy> resolve(LinkedAccountOperationType operationType) {
        return strategies.stream()
                .filter(strategy -> strategy.supports() == operationType)
                .findFirst();
    }
}
