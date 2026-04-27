package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.springframework.stereotype.Component;

@Component
public class CheckingAccountRuleStrategy extends AbstractAccountTypeRuleStrategy {

    @Override
    public String supports() {
        return GlobalConstants.TIPY_CHECKING;
    }

    @Override
    public void validateTransferDeposit(AccountDocument account, int currentMovements) {
        validateMaintenanceFee(account);
    }

    @Override
    public void validateWithdraw(AccountDocument account, int currentMovements) {
        validateMaintenanceFee(account);
    }

    private void validateMaintenanceFee(AccountDocument account) {
        if (account.getMaintenanceFee() == null || account.getMaintenanceFee() < 0) {
            throw new BusinessRuleException("Checking account maintenance fee is invalid");
        }
    }
}
