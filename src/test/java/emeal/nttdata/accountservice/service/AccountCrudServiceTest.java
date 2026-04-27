package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.exception.AccountNotFoundException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.port.AccountCachePort;
import emeal.nttdata.accountservice.port.AccountStorePort;
import io.reactivex.rxjava3.observers.TestObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountCrudService Test Suite")
class AccountCrudServiceTest {

    @Mock
    private AccountStorePort store;

    @Mock
    private AccountCachePort cachePort;

    @Mock
    private AccountMapper mapper;

    @Mock
    private AccountUpdateValidator updateValidator;

    @InjectMocks
    private AccountCrudService accountCrudService;

    private String accountId;
    private AccountDocument mockAccountDocument;
    private AccountResponse mockAccountResponse;
    private AccountRequest mockAccountRequest;

    @BeforeEach
    void setUp() {
        accountId = "ACC123";
        mockAccountDocument = new AccountDocument();
        mockAccountDocument.setId(accountId);
        mockAccountDocument.setAccountNumber("001-123456789");
        mockAccountDocument.setBalance(1000.0);

        mockAccountResponse = new AccountResponse();
        mockAccountResponse.setId(accountId);
        mockAccountResponse.setAccountNumber("001-123456789");
        mockAccountResponse.setBalance(1000.0);

        mockAccountRequest = new AccountRequest();
        mockAccountRequest.setMaintenanceFee(15.0);
    }

    @Test
    @DisplayName("findById - Should return account response when account exists")
    void testFindByIdSuccess() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));
        when(mapper.toResponse(mockAccountDocument)).thenReturn(mockAccountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountCrudService
                .findById(accountId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getId().equals(accountId));
        verify(store, times(1)).findById(accountId);
        verify(mapper, times(1)).toResponse(mockAccountDocument);
    }

    @Test
    @DisplayName("findById - Should return error when account not found")
    void testFindByIdNotFound() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<AccountResponse> testObserver = accountCrudService
                .findById(accountId)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
        verify(mapper, never()).toResponse(any());
    }

    @Test
    @DisplayName("findAll - Should return observable of all accounts")
    void testFindAllSuccess() {
        // Arrange
        AccountDocument account1 = new AccountDocument();
        account1.setId("ACC001");
        AccountDocument account2 = new AccountDocument();
        account2.setId("ACC002");

        AccountResponse response1 = new AccountResponse();
        response1.setId("ACC001");
        AccountResponse response2 = new AccountResponse();
        response2.setId("ACC002");

        when(store.findAll()).thenReturn(Flux.just(account1, account2));
        when(mapper.toResponse(account1)).thenReturn(response1);
        when(mapper.toResponse(account2)).thenReturn(response2);

        // Act
        TestObserver<AccountResponse> testObserver = accountCrudService
                .findAll()
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(2);
        verify(store, times(1)).findAll();
        verify(mapper, times(1)).toResponse(account1);
        verify(mapper, times(1)).toResponse(account2);
    }

    @Test
    @DisplayName("findByCustomerId - Should return observable of accounts for customer")
    void testFindByCustomerIdSuccess() {
        // Arrange
        String customerId = "CUST123";
        AccountDocument account1 = new AccountDocument();
        account1.setId("ACC001");
        account1.setCustomerId(customerId);

        AccountResponse response1 = new AccountResponse();
        response1.setId("ACC001");
        response1.setCustomerId(customerId);

        when(store.findByCustomerId(customerId)).thenReturn(Flux.just(account1));
        when(mapper.toResponse(account1)).thenReturn(response1);

        // Act
        TestObserver<AccountResponse> testObserver = accountCrudService
                .findByCustomerId(customerId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        testObserver.assertValue(response -> response.getCustomerId().equals(customerId));
        verify(store, times(1)).findByCustomerId(customerId);
        verify(mapper, times(1)).toResponse(account1);
    }

    @Test
    @DisplayName("update - Should return updated account response when successful")
    void testUpdateSuccess() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));
        when(store.save(mockAccountDocument)).thenReturn(Mono.just(mockAccountDocument));
        when(cachePort.save(mockAccountDocument))
                .thenReturn(Mono.empty());
        when(mapper.toResponse(mockAccountDocument)).thenReturn(mockAccountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountCrudService
                .update(accountId, mockAccountRequest)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(store, times(1)).findById(accountId);
        verify(updateValidator, times(1)).validate(mockAccountDocument, mockAccountRequest);
        verify(mapper, times(1)).updateDocument(mockAccountDocument, mockAccountRequest);
        verify(store, times(1)).save(mockAccountDocument);
        verify(cachePort, times(1)).save(mockAccountDocument);
        verify(mapper, times(1)).toResponse(mockAccountDocument);
    }

    @Test
    @DisplayName("update - Should return error when account not found")
    void testUpdateNotFound() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<AccountResponse> testObserver = accountCrudService
                .update(accountId, mockAccountRequest)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
        verify(updateValidator, never()).validate(any(), any());
        verify(mapper, never()).updateDocument(any(), any());
    }

    @Test
    @DisplayName("delete - Should complete successfully when account is deleted")
    void testDeleteSuccess() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));
        when(store.deleteById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<Void> testObserver = accountCrudService
                .delete(accountId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        verify(store, times(1)).findById(accountId);
        verify(store, times(1)).deleteById(accountId);
    }

    @Test
    @DisplayName("delete - Should return error when account not found")
    void testDeleteNotFound() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<Void> testObserver = accountCrudService
                .delete(accountId)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        verify(store, times(1)).findById(accountId);
        verify(store, never()).deleteById(any());
    }
}
