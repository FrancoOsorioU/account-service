package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@AllArgsConstructor
public class AccountBusinessRuleValidator implements AccountValidator {

    private final AccountStorePort accountStore;

    @Override
    public Mono<Void> validate(AccountRequest request) {
        String accountType = request.getAccountType().getValue();
        String customerType = String.valueOf(request.getCustomerType());
        String customerId = request.getCustomerId();

        return switch (accountType) {
            case GlobalConstants.TIPY_SAVINGS -> validateSavings(customerId, customerType);
            case GlobalConstants.TIPY_CHECKING -> validateChecking(customerId, customerType);
            case GlobalConstants.TIPY_FIXED_TERM -> validateFixedTerm(customerType);
            default -> Mono.error(new BusinessRuleException(
                    GlobalConstants.MSJ_NOEXISTE_TIPO + accountType));
        };
    }

    private Mono<Void> validateSavings(String customerId, String customerType) {
        if (isEmpresarial(customerType)) {
            return Mono.error(new BusinessRuleException(
                    "Cliente empresarial no puede tener cuenta de ahorro"));
        }
        return validateUniquePerCustomer(customerId, GlobalConstants.TIPY_SAVINGS);
    }

    private Mono<Void> validateChecking(String customerId, String customerType) {
        if (isPersonal(customerType)) {
            return validateUniquePerCustomer(customerId, GlobalConstants.TIPY_CHECKING);
        }
        return Mono.empty();
    }

    private Mono<Void> validateFixedTerm(String customerType) {
        if (isEmpresarial(customerType)) {
            return Mono.error(new BusinessRuleException(
                    "Cliente empresarial no puede tener cuenta de plazo fijo"));
        }
        return Mono.empty();
    }

    private Mono<Void> validateUniquePerCustomer(String customerId, String accountType) {
        return accountStore.existsByCustomerIdAndAccountType(customerId, accountType)
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessRuleException(
                        GlobalConstants.MSJ_ALREADY_ACCOUNT + accountType))
                        : Mono.empty()
                );
    }

    private boolean isPersonal(String t) {
        return "PERSONAL".equals(t) || "PERSONAL_VIP".equals(t);
    }

    private boolean isEmpresarial(String t) {
        return "BUSINESS".equals(t) || "BUSINESS_PYME".equals(t);
    }
}
