package emeal.nttdata.accountservice.service.strategy;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class FixedTermAccountRuleStrategy extends AbstractAccountTypeRuleStrategy {

    @Override
    public String supports() {
        return GlobalConstants.TIPY_FIXED_TERM;
    }

    @Override
    public void validateTransferDeposit(AccountDocument account, int currentMovements) {
        Integer allowedMovementDay = validateAllowedMovementDay(account);
        int currentDay = LocalDate.now().getDayOfMonth();

        if (currentDay != allowedMovementDay) {
            throw new BusinessRuleException(
                    "Deposits are only allowed on day " + allowedMovementDay + " of each month"
            );
        }

        if (currentMovements >= 1) {
            throw new BusinessRuleException(
                    "Fixed-term account only allows one movement on the configured day of the month"
            );
        }
    }

    @Override
    public void validateWithdraw(AccountDocument account, int currentMovements) {
        Integer allowedMovementDay = validateAllowedMovementDay(account);
        int currentDay = LocalDate.now().getDayOfMonth();

        if (currentDay != allowedMovementDay) {
            throw new BusinessRuleException(
                    "Withdrawals are only allowed on day " + allowedMovementDay + " of each month"
            );
        }

        if (currentMovements >= 1) {
            throw new BusinessRuleException(
                    "Fixed-term account only allows one movement on the configured day of the month"
            );
        }
    }

    private Integer validateAllowedMovementDay(AccountDocument account) {
        Integer allowedMovementDay = account.getAllowedMovementDay();

        if (allowedMovementDay == null || allowedMovementDay < 1 || allowedMovementDay > 31) {
            throw new BusinessRuleException("Fixed-term account allowed movement day is invalid");
        }

        return allowedMovementDay;
    }
}
