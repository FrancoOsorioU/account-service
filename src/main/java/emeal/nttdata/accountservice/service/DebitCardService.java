package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.model.AccountResponse;
import io.reactivex.rxjava3.core.Single;

public interface DebitCardService {
    Single<AccountResponse> assignDebitCard(String accountId);
    Single<AccountResponse> cancelDebitCard(String accountId);
    Single<AccountDocument> paymentProcess(String accountId, Double amount);

}
