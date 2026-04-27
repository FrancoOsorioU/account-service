package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.TransactionRequest;
import emeal.nttdata.accountservice.exception.AccountNotFoundException;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.SameCustomerTransferRequest;
import emeal.nttdata.accountservice.model.ThirdPartyTransferRequest;
import emeal.nttdata.accountservice.model.TransferResponse;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.TransactionPublisherPort;
import emeal.nttdata.accountservice.service.strategy.AccountTypeRuleResolver;
import emeal.nttdata.accountservice.service.strategy.AccountTypeRuleStrategy;
import emeal.nttdata.accountservice.service.support.AccountMovementTracker;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import io.reactivex.rxjava3.observers.TestObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountTransferUseCase Test Suite")
class AccountTransferUseCaseTest {

    @Mock
    private AccountStorePort store;

    @Mock
    private AccountMapper mapper;

    @Mock
    private TransactionPublisherPort transactionPublisher;

    @Mock
    private AccountTypeRuleResolver accountTypeRuleResolver;

    @Mock
    private AccountMovementTracker movementTracker;

    @InjectMocks
    private AccountTransferUseCase accountTransferUseCase;

    private String fromAccountId;
    private String toAccountId;
    private AccountDocument fromAccount;
    private AccountDocument toAccount;
    private SameCustomerTransferRequest sameCustomerRequest;
    private ThirdPartyTransferRequest thirdPartyRequest;
    private TransferResponse mockTransferResponse;

    @BeforeEach
    void setUp() {
        fromAccountId = "ACC001";
        toAccountId = "ACC002";

        fromAccount = new AccountDocument();
        fromAccount.setId(fromAccountId);
        fromAccount.setAccountNumber("001-111111111");
        fromAccount.setBalance(1000.0);
        fromAccount.setStatus(GlobalConstants.STT_ACTIV);
        fromAccount.setAccountType("SAVINGS");
        fromAccount.setCustomerId("CUST123");

        toAccount = new AccountDocument();
        toAccount.setId(toAccountId);
        toAccount.setAccountNumber("001-222222222");
        toAccount.setBalance(500.0);
        toAccount.setStatus(GlobalConstants.STT_ACTIV);
        toAccount.setAccountType("CHECKING");
        toAccount.setCustomerId("CUST123");

        sameCustomerRequest = new SameCustomerTransferRequest();
        sameCustomerRequest.setFromAccountId(fromAccountId);
        sameCustomerRequest.setToAccountId(toAccountId);
        sameCustomerRequest.setAmount(200.0);
        sameCustomerRequest.setDescription("Transfer between own accounts");

        thirdPartyRequest = new ThirdPartyTransferRequest();
        thirdPartyRequest.setFromAccountId(fromAccountId);
        thirdPartyRequest.setToAccountId("ACC999");
        thirdPartyRequest.setAmount(300.0);
        thirdPartyRequest.setDescription("Transfer to third party");

        mockTransferResponse = new TransferResponse();
        mockTransferResponse.setTransferId("TRANSFER123");
        mockTransferResponse.setAmount(200.0);
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return transfer response when successful")
    void testTransferBetweenOwnAccountsSuccess() {
        // Arrange
        doReturn(Mono.just(fromAccount)).when(store).findById(fromAccountId);
        doReturn(Mono.just(toAccount)).when(store).findById(toAccountId);
        when(movementTracker.resolveCurrentMonthMovements(any())).thenReturn(0);
        when(accountTypeRuleResolver.resolve(anyString())).thenReturn(mock(AccountTypeRuleStrategy.class));
        doReturn(Mono.just(fromAccount)).when(store).save(fromAccount);
        doReturn(Mono.just(toAccount)).when(store).save(toAccount);
        when(transactionPublisher.publish(any())).thenReturn(Mono.empty());
        when(mapper.toTransferResponse(anyString(), any(), any(), anyDouble(), anyDouble(), anyDouble(), anyString(), anyString()))
                .thenReturn(mockTransferResponse);

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById(toAccountId);
        verify(movementTracker, times(1)).resolveCurrentMonthMovements(fromAccount);
        verify(movementTracker, times(1)).resolveCurrentMonthMovements(toAccount);
        verify(accountTypeRuleResolver, times(3)).resolve(anyString());
        verify(store, times(1)).save(fromAccount);
        verify(store, times(1)).save(toAccount);
        verify(transactionPublisher, times(2)).publish(any(TransactionRequest.class));
        verify(mapper, times(1)).toTransferResponse(
                anyString(), any(), any(), anyDouble(), anyDouble(), anyDouble(), anyString(), anyString()
        );
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return error when from account not found")
    void testTransferBetweenOwnAccountsFromAccountNotFound() {
        // Arrange
        doReturn(Mono.empty()).when(store).findById(fromAccountId);
        doReturn(Mono.just(toAccount)).when(store).findById(toAccountId);

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById(toAccountId);
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return error when to account not found")
    void testTransferBetweenOwnAccountsToAccountNotFound() {
        // Arrange
        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById(toAccountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById(toAccountId);
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return error when accounts are the same")
    void testTransferBetweenOwnAccountsSameAccount() {
        // Arrange
        sameCustomerRequest.setToAccountId(fromAccountId); // Same account
        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(2)).findById(fromAccountId);
        //verify(store, times(1)).findById(fromAccountId);
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return error when from account is not active")
    void testTransferBetweenOwnAccountsFromAccountInactive() {
        // Arrange
        fromAccount.setStatus("INACTIVE");
        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById(toAccountId)).thenReturn(Mono.just(toAccount));

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById(toAccountId);
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return error when to account is not active")
    void testTransferBetweenOwnAccountsToAccountInactive() {
        // Arrange
        toAccount.setStatus("INACTIVE");
        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById(toAccountId)).thenReturn(Mono.just(toAccount));

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById(toAccountId);
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return error when insufficient balance")
    void testTransferBetweenOwnAccountsInsufficientBalance() {
        // Arrange
        fromAccount.setBalance(100.0); // Less than required 200.0
        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById(toAccountId)).thenReturn(Mono.just(toAccount));
        when(movementTracker.resolveCurrentMonthMovements(fromAccount)).thenReturn(0);
        when(accountTypeRuleResolver.resolve(anyString())).thenReturn(mock(AccountTypeRuleStrategy.class));

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById(toAccountId);
    }

    @Test
    @DisplayName("transferBetweenOwnAccounts - Should return error when accounts belong to different customers")
    void testTransferBetweenOwnAccountsDifferentCustomers() {
        // Arrange
        toAccount.setCustomerId("CUST999"); // Different customer
        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById(toAccountId)).thenReturn(Mono.just(toAccount));

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferBetweenOwnAccounts(sameCustomerRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById(toAccountId);
    }

    @Test
    @DisplayName("transferToThirdParty - Should return transfer response when successful")
    void testTransferToThirdPartySuccess() {
        // Arrange
        AccountDocument thirdPartyAccount = new AccountDocument();
        thirdPartyAccount.setId("ACC999");
        thirdPartyAccount.setAccountNumber("001-999999999");
        thirdPartyAccount.setBalance(1000.0);
        thirdPartyAccount.setStatus(GlobalConstants.STT_ACTIV);
        thirdPartyAccount.setAccountType("CHECKING");
        thirdPartyAccount.setCustomerId("CUST999");

        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById("ACC999")).thenReturn(Mono.just(thirdPartyAccount));
        when(movementTracker.resolveCurrentMonthMovements(fromAccount)).thenReturn(0);
        when(movementTracker.resolveCurrentMonthMovements(thirdPartyAccount)).thenReturn(0);
        when(accountTypeRuleResolver.resolve(anyString())).thenReturn(mock(AccountTypeRuleStrategy.class));
        when(store.save(fromAccount)).thenReturn(Mono.just(fromAccount));
        when(store.save(thirdPartyAccount)).thenReturn(Mono.just(thirdPartyAccount));
        when(transactionPublisher.publish(any(TransactionRequest.class))).thenReturn(Mono.empty());
        when(mapper.toTransferResponse(anyString(), any(), any(), anyDouble(), anyDouble(), anyDouble(), anyString(), anyString()))
                .thenReturn(mockTransferResponse);

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferToThirdParty(thirdPartyRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById("ACC999");
        verify(movementTracker, times(1)).resolveCurrentMonthMovements(fromAccount);
        verify(movementTracker, times(1)).resolveCurrentMonthMovements(thirdPartyAccount);
        verify(accountTypeRuleResolver, times(3)).resolve(anyString());
        verify(store, times(1)).save(fromAccount);
        verify(store, times(1)).save(thirdPartyAccount);
        verify(transactionPublisher, times(2)).publish(any());
    }

    @Test
    @DisplayName("transferToThirdParty - Should return error when accounts belong to same customer")
    void testTransferToThirdPartySameCustomer() {
        // Arrange
        AccountDocument sameCustomerAccount = new AccountDocument();
        sameCustomerAccount.setId("ACC999");
        sameCustomerAccount.setCustomerId("CUST123"); // Same customer as fromAccount

        when(store.findById(fromAccountId)).thenReturn(Mono.just(fromAccount));
        when(store.findById("ACC999")).thenReturn(Mono.just(sameCustomerAccount));

        // Act
        TestObserver<TransferResponse> testObserver = accountTransferUseCase
                .transferToThirdParty(thirdPartyRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(fromAccountId);
        verify(store, times(1)).findById("ACC999");
    }
}
