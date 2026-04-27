package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.springframework.stereotype.Component;

@Component
public class SavingsAccountRuleStrategy extends AbstractAccountTypeRuleStrategy {

    @Override
    public String supports() {
        return GlobalConstants.TIPY_SAVINGS;
    }

    @Override
    public void validateTransferDeposit(AccountDocument account, int currentMovements) {
        validateMovementLimit(account, currentMovements);
    }

    @Override
    public void validateWithdraw(AccountDocument account, int currentMovements) {
        validateMovementLimit(account, currentMovements);
    }

    private void validateMovementLimit(AccountDocument account, int currentMovements) {
        Integer monthlyMovementLimit = account.getMonthlyMovementLimit();

        if (monthlyMovementLimit == null || monthlyMovementLimit < 0) {
            throw new BusinessRuleException("Savings account monthly movement limit is invalid");
        }

        if (currentMovements >= monthlyMovementLimit) {
            throw new BusinessRuleException("Monthly movement limit exceeded for savings account");
        }
    }
}
