package emeal.nttdata.accountservice.port;

import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.dto.FindCustomerByIdEvent;
import io.reactivex.rxjava3.core.Single;

public interface CustomerValidationPort {
    Single<CustomerResponseEvent> validateCustomer(String correlationId, FindCustomerByIdEvent event);
}
