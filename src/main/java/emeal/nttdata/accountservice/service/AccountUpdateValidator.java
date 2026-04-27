package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.model.AccountRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AccountUpdateValidator {

    public void validate(AccountDocument existing, AccountRequest request) {
        String customerType = request.getCustomerType() != null
                ? request.getCustomerType().getValue()
                : null;

        if (customerType == null) {
            return;
        }

        if ("BUSINESS".equals(customerType)) {
            List<String> holders = request.getHolders() != null
                    ? request.getHolders()
                    : existing.getHolders();

            if (holders == null || holders.isEmpty()) {
                throw new BusinessRuleException("Business account must have at least one holder");
            }
        }

        if ("PERSONAL".equals(customerType)) {
            List<String> holders = request.getHolders() != null
                    ? request.getHolders()
                    : existing.getHolders();

            if (holders != null && holders.size() > 1) {
                throw new BusinessRuleException("Personal account can only have one holder");
            }
        }
    }
}
