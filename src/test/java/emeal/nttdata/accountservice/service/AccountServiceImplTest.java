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
import io.reactivex.rxjava3.observers.TestObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountServiceImpl Test Suite")
class AccountServiceImplTest {

    @Mock
    private AccountCreationUseCase accountCreationUseCase;

    @Mock
    private AccountCrudService accountCrudService;

    @Mock
    private AccountMovementService accountMovementService;

    @Mock
    private AccountTransferUseCase accountTransferUseCase;

    @Mock
    private LinkedDebitCardOperationService linkedDebitCardOperationService;

    @InjectMocks
    private AccountServiceImpl accountService;

    private String accountId;
    private String correlationId;
    private AccountResponse mockAccountResponse;
    private ThirdPartyCreditPaymentRequest paymentRequest;

    @BeforeEach
    void setUp() {
        accountId = "ACC123";
        correlationId = "CORR456";
        mockAccountResponse = new AccountResponse();
        mockAccountResponse.setId(accountId);
        mockAccountResponse.setBalance(1000.0);
        mockAccountResponse.setAccountNumber("001-123456789");

        paymentRequest = new ThirdPartyCreditPaymentRequest();
        paymentRequest.setAmount(100.0);
        paymentRequest.setCreditId("CREDIT123");
        paymentRequest.setDescription("Test payment");
    }

    // ==================== payThirdPartyCredit Tests ====================

    @Test
    @DisplayName("payThirdPartyCredit - Should return account response when payment is successful")
    void testPayThirdPartyCreditSuccess() {
        // Arrange
        when(accountMovementService.payThirdPartyCredit(accountId, paymentRequest, correlationId))
                .thenReturn(Single.just(mockAccountResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .payThirdPartyCredit(accountId, paymentRequest, correlationId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getId().equals(accountId));
        verify(accountMovementService, times(1)).payThirdPartyCredit(accountId, paymentRequest, correlationId);
    }

    @Test
    @DisplayName("payThirdPartyCredit - Should return error when account not found")
    void testPayThirdPartyCreditAccountNotFound() {
        // Arrange
        when(accountMovementService.payThirdPartyCredit(accountId, paymentRequest, correlationId))
                .thenReturn(Single.error(new RuntimeException("Account not found")));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .payThirdPartyCredit(accountId, paymentRequest, correlationId)
                .test();

        // Assert
        testObserver.assertError(RuntimeException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(accountMovementService, times(1)).payThirdPartyCredit(accountId, paymentRequest, correlationId);
    }

    @Test
    @DisplayName("payThirdPartyCredit - Should return error when insufficient balance")
    void testPayThirdPartyCreditInsufficientBalance() {
        // Arrange
        when(accountMovementService.payThirdPartyCredit(accountId, paymentRequest, correlationId))
                .thenReturn(Single.error(new RuntimeException("Insufficient balance")));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .payThirdPartyCredit(accountId, paymentRequest, correlationId)
                .test();

        // Assert
        testObserver.assertError(RuntimeException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(accountMovementService, times(1)).payThirdPartyCredit(accountId, paymentRequest, correlationId);
    }

    // ==================== payWithDebitCard Tests ====================

    @Test
    @DisplayName("payWithDebitCard - Should return account response when payment is successful")
    void testPayWithDebitCardSuccess() {
        // Arrange
        DebitCardPaymentRequest debitPaymentRequest = new DebitCardPaymentRequest();
        debitPaymentRequest.setAmount(50.0);
        debitPaymentRequest.setCardNumber("4532-1234-5678-9012");
        debitPaymentRequest.setDescription("Debit card payment");

        when(accountMovementService.payWithDebitCard(accountId, debitPaymentRequest))
                .thenReturn(Single.just(mockAccountResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .payWithDebitCard(accountId, debitPaymentRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getBalance().equals(1000.0));
        verify(accountMovementService, times(1)).payWithDebitCard(accountId, debitPaymentRequest);
    }

    // ==================== Transfer Tests ====================

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return transfer response when successful")
    void testTransferBetweenOwnAccountsSuccess() {
        // Arrange
        SameCustomerTransferRequest transferRequest = new SameCustomerTransferRequest();
        transferRequest.setFromAccountId("ACC001");
        transferRequest.setToAccountId("ACC002");
        transferRequest.setAmount(200.0);
        transferRequest.setDescription("Transfer between own accounts");

        TransferResponse transferResponse = new TransferResponse();
        transferResponse.setTransferId("TRANSFER123");
        transferResponse.setAmount(200.0);

        when(accountTransferUseCase.transferBetweenOwnAccounts(transferRequest))
                .thenReturn(Single.just(transferResponse));

        // Act
        TestObserver<TransferResponse> testObserver = accountService
                .transferBetweenOwnAccounts(transferRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getAmount().equals(200.0));
        verify(accountTransferUseCase, times(1)).transferBetweenOwnAccounts(transferRequest);
    }

    @Test
    @DisplayName("transferToThirdParty - Should return transfer response when successful")
    void testTransferToThirdPartySuccess() {
        // Arrange
        ThirdPartyTransferRequest transferRequest = new ThirdPartyTransferRequest();
        transferRequest.setFromAccountId("ACC001");
        transferRequest.setToAccountId("ACC999");
        transferRequest.setAmount(300.0);

        TransferResponse transferResponse = new TransferResponse();
        transferResponse.setTransferId("TRANSFER456");
        transferResponse.setAmount(300.0);

        when(accountTransferUseCase.transferToThirdParty(transferRequest))
                .thenReturn(Single.just(transferResponse));

        // Act
        TestObserver<TransferResponse> testObserver = accountService
                .transferToThirdParty(transferRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(accountTransferUseCase, times(1)).transferToThirdParty(transferRequest);
    }

    // ==================== Withdrawal Tests ====================

    @Test
    @DisplayName("withdrawFromAccount - Should return account response when withdrawal is successful")
    void testWithdrawFromAccountSuccess() {
        // Arrange
        AccountMovementRequest withdrawRequest = new AccountMovementRequest();
        withdrawRequest.setAmount(100.0);
        withdrawRequest.setDescription("ATM withdrawal");

        when(accountMovementService.withdrawFromAccount(accountId, withdrawRequest))
                .thenReturn(Single.just(mockAccountResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .withdrawFromAccount(accountId, withdrawRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(accountMovementService, times(1)).withdrawFromAccount(accountId, withdrawRequest);
    }

    // ==================== Deposit Tests ====================

    @Test
    @DisplayName("depositToAccount - Should return account response when deposit is successful")
    void testDepositToAccountSuccess() {
        // Arrange
        AccountMovementRequest depositRequest = new AccountMovementRequest();
        depositRequest.setAmount(500.0);
        depositRequest.setDescription("Deposit at counter");

        when(accountMovementService.depositToAccount(accountId, depositRequest))
                .thenReturn(Single.just(mockAccountResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .depositToAccount(accountId, depositRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(accountMovementService, times(1)).depositToAccount(accountId, depositRequest);
    }

    // ==================== CRUD Tests ====================

    @Test
    @DisplayName("createAccount - Should return account response when account is created")
    void testCreateAccountSuccess() {
        // Arrange
        AccountRequest accountRequest = new AccountRequest();
        accountRequest.setCustomerId("CUST123");
        accountRequest.setAccountType(AccountRequest.AccountTypeEnum.SAVINGS);
        accountRequest.setBalance(1000.0);

        when(accountCreationUseCase.create(accountRequest))
                .thenReturn(Single.just(mockAccountResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .createAccount(accountRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(accountCreationUseCase, times(1)).create(accountRequest);
    }

    @Test
    @DisplayName("findAccountById - Should return account response when account is found")
    void testFindAccountByIdSuccess() {
        // Arrange
        when(accountCrudService.findById(accountId))
                .thenReturn(Single.just(mockAccountResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .findAccountById(accountId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getId().equals(accountId));
        verify(accountCrudService, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("findAccountById - Should return error when account not found")
    void testFindAccountByIdNotFound() {
        // Arrange
        when(accountCrudService.findById(accountId))
                .thenReturn(Single.error(new RuntimeException("Account not found")));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .findAccountById(accountId)
                .test();

        // Assert
        testObserver.assertError(RuntimeException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(accountCrudService, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("findAllAccounts - Should return observable of account responses")
    void testFindAllAccountsSuccess() {
        // Arrange
        AccountResponse account1 = new AccountResponse();
        account1.setId("ACC001");
        AccountResponse account2 = new AccountResponse();
        account2.setId("ACC002");

        when(accountCrudService.findAll())
                .thenReturn(Observable.just(account1, account2));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .findAllAccounts()
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(2);
        verify(accountCrudService, times(1)).findAll();
    }

    @Test
    @DisplayName("findAccountsByCustomerId - Should return observable of accounts for customer")
    void testFindAccountsByCustomerIdSuccess() {
        // Arrange
        String customerId = "CUST123";
        AccountResponse account1 = new AccountResponse();
        account1.setId("ACC001");
        account1.setCustomerId(customerId);

        when(accountCrudService.findByCustomerId(customerId))
                .thenReturn(Observable.just(account1));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .findAccountsByCustomerId(customerId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getCustomerId().equals(customerId));
        verify(accountCrudService, times(1)).findByCustomerId(customerId);
    }

    @Test
    @DisplayName("updateAccount - Should return updated account response")
    void testUpdateAccountSuccess() {
        // Arrange
        AccountRequest updateRequest = new AccountRequest();
        updateRequest.setMaintenanceFee(15.0);

        when(accountCrudService.update(accountId, updateRequest))
                .thenReturn(Single.just(mockAccountResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountService
                .updateAccount(accountId, updateRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(accountCrudService, times(1)).update(accountId, updateRequest);
    }

    @Test
    @DisplayName("deleteAccount - Should complete successfully when account is deleted")
    void testDeleteAccountSuccess() {
        // Arrange
        when(accountCrudService.delete(accountId))
                .thenReturn(Completable.complete());

        // Act
        TestObserver<Void> testObserver = accountService
                .deleteAccount(accountId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        verify(accountCrudService, times(1)).delete(accountId);
    }

    // ==================== Linked Debit Card Tests ====================

    @Test
    @DisplayName("processLinkedDebitCardOperation - Should return operation response when successful")
    void testProcessLinkedDebitCardOperationSuccess() {
        // Arrange
        LinkedDebitCardOperationEvent event = new LinkedDebitCardOperationEvent();
        event.setDebitCardNumber("4532-1234-5678-9012");
        event.setAmount(100.0);

        LinkedDebitCardOperationResponseEvent responseEvent = new LinkedDebitCardOperationResponseEvent();
        responseEvent.setSuccess(Boolean.TRUE);
        responseEvent.setCorrelationId(correlationId);

        when(linkedDebitCardOperationService.process(correlationId, event))
                .thenReturn(Single.just(responseEvent));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver = accountService
                .processLinkedDebitCardOperation(correlationId, event)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getSuccess().equals(Boolean.TRUE));
        verify(linkedDebitCardOperationService, times(1)).process(correlationId, event);
    }

    @Test
    @DisplayName("processLinkedDebitCardOperation - Should return error response when operation fails")
    void testProcessLinkedDebitCardOperationFailure() {
        // Arrange
        LinkedDebitCardOperationEvent event = new LinkedDebitCardOperationEvent();
        event.setDebitCardNumber("4532-INVALID");

        LinkedDebitCardOperationResponseEvent errorResponse = new LinkedDebitCardOperationResponseEvent();
        errorResponse.setSuccess(Boolean.FALSE);
        errorResponse.setMessage("Card not found");

        when(linkedDebitCardOperationService.process(correlationId, event))
                .thenReturn(Single.just(errorResponse));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver = accountService
                .processLinkedDebitCardOperation(correlationId, event)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getSuccess().equals(Boolean.FALSE));
        verify(linkedDebitCardOperationService, times(1)).process(correlationId, event);
    }
}
