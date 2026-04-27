package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.accountservice.exception.ServiceUnavailableException;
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
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountCreationUseCase accountCreationUseCase;
    private final AccountCrudService accountCrudService;
    private final AccountMovementService accountMovementService;
    private final AccountTransferUseCase accountTransferUseCase;
    private final LinkedDebitCardOperationService linkedDebitCardOperationService;

    @Override
    public Single<AccountResponse> payThirdPartyCredit(String accountId,
                                                       ThirdPartyCreditPaymentRequest request,
                                                       String correlationId) {
        return accountMovementService.payThirdPartyCredit(accountId, request, correlationId);
    }

    @Override
    public Single<AccountResponse> payWithDebitCard(String accountId, DebitCardPaymentRequest request) {
        return accountMovementService.payWithDebitCard(accountId, request);
    }

    @Override
    public Single<TransferResponse> transferBetweenOwnAccounts(SameCustomerTransferRequest request) {
        return accountTransferUseCase.transferBetweenOwnAccounts(request);
    }

    @Override
    public Single<TransferResponse> transferToThirdParty(ThirdPartyTransferRequest request) {
        return accountTransferUseCase.transferToThirdParty(request);
    }

    @Override
    public Single<AccountResponse> withdrawFromAccount(String id, AccountMovementRequest request) {
        return accountMovementService.withdrawFromAccount(id, request);
    }

    @Override
    public Single<LinkedDebitCardOperationResponseEvent> processLinkedDebitCardOperation(String correlationId,
                                                                                         LinkedDebitCardOperationEvent event) {
        return linkedDebitCardOperationService.process(correlationId, event);
    }

  //  @CircuitBreaker(name = "default", fallbackMethod = "fallbackDeposit")
    @Override
    public Single<AccountResponse> depositToAccount(String id, AccountMovementRequest request) {
        return accountMovementService.depositToAccount(id, request);
    }

  //  @CircuitBreaker(name = "default", fallbackMethod = "fallbackCreate")
    @Override
    public Single<AccountResponse> createAccount(AccountRequest request) {
        return accountCreationUseCase.create(request);
    }

   // @CircuitBreaker(name = "default", fallbackMethod = "fallbackFindById")
    @Override
    public Single<AccountResponse> findAccountById(String id) {
        return accountCrudService.findById(id);
    }

  //  @CircuitBreaker(name = "default", fallbackMethod = "fallbackFindAll")
    @Override
    public Observable<AccountResponse> findAllAccounts() {
        return accountCrudService.findAll();
    }

   // @CircuitBreaker(name = "default", fallbackMethod = "fallbackFindByCustomerId")
    @Override
    public Observable<AccountResponse> findAccountsByCustomerId(String customerId) {
        return accountCrudService.findByCustomerId(customerId);
    }

   // @CircuitBreaker(name = "default", fallbackMethod = "fallbackUpdate")
    @Override
    public Single<AccountResponse> updateAccount(String id, AccountRequest request) {
        return accountCrudService.update(id, request);
    }

    //@CircuitBreaker(name = "default", fallbackMethod = "fallbackDelete")
    @Override
    public Completable deleteAccount(String id) {
        return accountCrudService.delete(id);
    }

    public Single<AccountResponse> fallbackDeposit(String id, AccountMovementRequest req, Exception e) {
        return Single.error(new ServiceUnavailableException("account-service"));
    }

    public Single<AccountResponse> fallbackCreate(AccountRequest req, Exception e) {
        return Single.error(new ServiceUnavailableException("account-service"));
    }

    public Single<AccountResponse> fallbackFindById(String id, Exception e) {
        return Single.error(new ServiceUnavailableException("account-service"));
    }

    public Observable<AccountResponse> fallbackFindAll(Exception e) {
        return Observable.error(new ServiceUnavailableException("account-service"));
    }

    public Observable<AccountResponse> fallbackFindByCustomerId(String customerId, Exception e) {
        return Observable.error(new ServiceUnavailableException("account-service"));
    }

    public Single<AccountResponse> fallbackUpdate(String id, AccountRequest req, Exception e) {
        return Single.error(new ServiceUnavailableException("account-service"));
    }

    public Completable fallbackDelete(String id, Exception e) {
        return Completable.error(new ServiceUnavailableException("account-service"));
    }
}
