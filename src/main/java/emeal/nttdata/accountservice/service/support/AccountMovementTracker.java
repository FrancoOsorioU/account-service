package emeal.nttdata.accountservice.service.support;

import emeal.nttdata.accountservice.document.AccountDocument;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Objects;

@Component
public class AccountMovementTracker {

    public int resolveCurrentMonthMovements(AccountDocument account) {
        LocalDate today = LocalDate.now();

        boolean sameMonth = Objects.equals(account.getMovementMonth(), today.getMonthValue())
                && Objects.equals(account.getMovementYear(), today.getYear());

        if (!sameMonth) {
            return 0;
        }

        return account.getCurrentMonthMovements() == null ? 0 : account.getCurrentMonthMovements();
    }

    public void registerMovement(AccountDocument account) {
        LocalDate today = LocalDate.now();

        boolean sameMonth = Objects.equals(account.getMovementMonth(), today.getMonthValue())
                && Objects.equals(account.getMovementYear(), today.getYear());

        if (!sameMonth) {
            account.setCurrentMonthMovements(1);
            account.setMovementMonth(today.getMonthValue());
            account.setMovementYear(today.getYear());
            return;
        }

        int current = account.getCurrentMonthMovements() == null ? 0 : account.getCurrentMonthMovements();
        account.setCurrentMonthMovements(current + 1);
        account.setMovementMonth(today.getMonthValue());
        account.setMovementYear(today.getYear());
    }
}
