package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;

public interface AccountTypeRuleStrategy {
    String supports();
    void validateTransferDeposit(AccountDocument account, int currentMovements);
    void validateWithdraw(AccountDocument account, int currentMovements);
    double calculateWithdrawFee(AccountDocument account, int currentMovements);
}
