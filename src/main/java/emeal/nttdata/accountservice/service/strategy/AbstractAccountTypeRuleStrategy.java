package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.exception.BusinessRuleException;

public abstract class AbstractAccountTypeRuleStrategy implements AccountTypeRuleStrategy {

    @Override
    public double calculateWithdrawFee(AccountDocument account, int currentMovements) {
        Integer maxFreeTransactions = account.getMaxFreeTransactions();
        Double transactionFee = account.getTransactionFee();

        if (maxFreeTransactions == null || transactionFee == null) {
            return 0.0;
        }

        if (maxFreeTransactions < 0 || transactionFee < 0) {
            throw new BusinessRuleException("Transaction fee configuration is invalid");
        }

        return currentMovements >= maxFreeTransactions ? transactionFee : 0.0;
    }
}
