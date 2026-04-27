package emeal.nttdata.accountservice.port;

import emeal.nttdata.accountservice.dto.CheckCustomerDebtEvent;
import emeal.nttdata.accountservice.dto.CreditDebtResponse;
import io.reactivex.rxjava3.core.Single;

public interface CreditDebtValidationPort {
    Single<CreditDebtResponse> validateDebt(String correlationId, CheckCustomerDebtEvent event);
}
