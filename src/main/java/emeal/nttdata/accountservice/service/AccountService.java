package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.accountservice.model.AccountMovementRequest;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.model.DebitCardPaymentRequest;
import emeal.nttdata.accountservice.model.SameCustomerTransferRequest;
import emeal.nttdata.accountservice.model.ThirdPartyCreditPaymentRequest;
import emeal.nttdata.accountservice.model.ThirdPartyTransferRequest;
import emeal.nttdata.accountservice.model.TransferResponse;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;

public interface AccountService {

    Single<AccountResponse> createAccount(AccountRequest request);
    Single<AccountResponse> findAccountById(String id);
    Observable<AccountResponse> findAllAccounts();
    Observable<AccountResponse> findAccountsByCustomerId(String customerId);
    Single<AccountResponse> updateAccount(String id, AccountRequest request);
    Completable deleteAccount(String id);
    Single<AccountResponse> depositToAccount(String id, AccountMovementRequest request);
    Single<AccountResponse> withdrawFromAccount(String id, AccountMovementRequest request);
    Single<LinkedDebitCardOperationResponseEvent> processLinkedDebitCardOperation(
            String correlationId,
            LinkedDebitCardOperationEvent event
    );
    Single<TransferResponse> transferBetweenOwnAccounts(SameCustomerTransferRequest request);
    Single<TransferResponse> transferToThirdParty(ThirdPartyTransferRequest request);
    Single<AccountResponse> payWithDebitCard(String accountId, DebitCardPaymentRequest request);
    Single<AccountResponse> payThirdPartyCredit(String accountId, ThirdPartyCreditPaymentRequest request, String correlationId);
}
