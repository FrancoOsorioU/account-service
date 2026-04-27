package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.document.DebitCardDocument;
import emeal.nttdata.accountservice.exception.AccountNotFoundException;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.port.AccountCachePort;
import emeal.nttdata.accountservice.port.AccountStorePort;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DebitCardServiceImpl Test Suite")
class DebitCardServiceImplTest {

    @Mock
    private AccountStorePort store;

    @Mock
    private AccountMapper mapper;

    @Mock
    private DebitCardGenerator cardGenerator;

    @Mock
    private AccountCachePort cachePort;

    @InjectMocks
    private DebitCardServiceImpl debitCardService;

    private String accountId;
    private AccountDocument mockAccountDocument;
    private AccountResponse mockAccountResponse;
    private DebitCardDocument mockDebitCardDocument;

    @BeforeEach
    void setUp() {
        accountId = "ACC123";
        mockAccountDocument = new AccountDocument();
        mockAccountDocument.setId(accountId);
        mockAccountDocument.setAccountNumber("001-123456789");
        mockAccountDocument.setCustomerId("CUST123");
        mockAccountDocument.setBalance(1000.0);
        mockAccountDocument.setStatus(GlobalConstants.STT_ACTIV);

        mockAccountResponse = new AccountResponse();
        mockAccountResponse.setId(accountId);
        mockAccountResponse.setAccountNumber("001-123456789");
        mockAccountResponse.setBalance(1000.0);

        mockDebitCardDocument = new DebitCardDocument();
        mockDebitCardDocument.setCardNumber("4532-1234-5678-9012");
        mockDebitCardDocument.setStatus(GlobalConstants.STT_ACTIV);
    }

    @Test
    @DisplayName("assignDebitCard - Should return account response when debit card is assigned successfully")
    void testAssignDebitCardSuccess() {
        // Arrange
        doReturn(Mono.just(mockAccountDocument)).when(store).findById(accountId);
        when(cardGenerator.generateCardNumber()).thenReturn("4532-1234-5678-9012");
        when(cardGenerator.generateExpiration()).thenReturn("12/28");
        doReturn(mockDebitCardDocument).when(mapper).toDebitCard(anyString(), anyString(), anyString());
        doReturn(Mono.just(mockAccountDocument)).when(store).save(mockAccountDocument);
        when(cachePort.save(mockAccountDocument)).thenReturn(Mono.empty());
        when(mapper.toResponse(mockAccountDocument)).thenReturn(mockAccountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = debitCardService
                .assignDebitCard(accountId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(store, times(1)).findById(accountId);
        verify(cardGenerator, times(1)).generateCardNumber();
        verify(cardGenerator, times(1)).generateExpiration();
        verify(mapper, times(1)).toDebitCard(anyString(), anyString(), anyString());
        verify(mapper, times(1)).addDebitCard(mockAccountDocument, mockDebitCardDocument);
        verify(store, times(1)).save(mockAccountDocument);
        verify(cachePort, times(1)).save(mockAccountDocument);
        verify(mapper, times(1)).toResponse(mockAccountDocument);
    }

    @Test
    @DisplayName("assignDebitCard - Should return error when account not found")
    void testAssignDebitCardAccountNotFound() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<AccountResponse> testObserver = debitCardService
                .assignDebitCard(accountId)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
        verify(cardGenerator, never()).generateCardNumber();
        verify(cardGenerator, never()).generateExpiration();
    }

    @Test
    @DisplayName("assignDebitCard - Should return error when account already has active debit card")
    void testAssignDebitCardAlreadyHasActiveCard() {
        // Arrange
        mockAccountDocument.setDebitCard(mockDebitCardDocument);
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = debitCardService
                .assignDebitCard(accountId)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
        verify(cardGenerator, never()).generateCardNumber();
        verify(cardGenerator, never()).generateExpiration();
    }

    @Test
    @DisplayName("cancelDebitCard - Should return account response when debit card is cancelled successfully")
    void testCancelDebitCardSuccess() {
        // Arrange
        mockAccountDocument.setDebitCard(mockDebitCardDocument);
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));
        when(store.save(mockAccountDocument)).thenReturn(Mono.just(mockAccountDocument));
        when(cachePort.save(mockAccountDocument)).thenReturn(Mono.empty());
        when(mapper.toResponse(mockAccountDocument)).thenReturn(mockAccountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = debitCardService
                .cancelDebitCard(accountId)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(store, times(1)).findById(accountId);
        verify(store, times(1)).save(mockAccountDocument);
        verify(cachePort, times(1)).save(mockAccountDocument);
        verify(mapper, times(1)).toResponse(mockAccountDocument);
        assertEquals(GlobalConstants.STT_CANCEL, mockDebitCardDocument.getStatus());
    }

    @Test
    @DisplayName("cancelDebitCard - Should return error when account not found")
    void testCancelDebitCardAccountNotFound() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<AccountResponse> testObserver = debitCardService
                .cancelDebitCard(accountId)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("cancelDebitCard - Should return error when account has no debit card")
    void testCancelDebitCardNoDebitCard() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = debitCardService
                .cancelDebitCard(accountId)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("cancelDebitCard - Should return error when debit card is already cancelled")
    void testCancelDebitCardAlreadyCancelled() {
        // Arrange
        mockDebitCardDocument.setStatus(GlobalConstants.STT_CANCEL);
        mockAccountDocument.setDebitCard(mockDebitCardDocument);
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = debitCardService
                .cancelDebitCard(accountId)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("paymentProcess - Should return account document when payment is successful")
    void testPaymentProcessSuccess() {
        // Arrange
        Double paymentAmount = 100.0;
        mockAccountDocument.setDebitCard(mockDebitCardDocument);
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));
        when(store.save(mockAccountDocument)).thenReturn(Mono.just(mockAccountDocument));
        when(cachePort.save(mockAccountDocument)).thenReturn(Mono.empty());

        // Act
        TestObserver<AccountDocument> testObserver = debitCardService
                .paymentProcess(accountId, paymentAmount)
                .test();

        // Assert
        testObserver.assertNoErrors();
        testObserver.assertComplete();
        testObserver.assertValueCount(1);
        verify(store, times(1)).findById(accountId);
        verify(store, times(1)).save(mockAccountDocument);
        verify(cachePort, times(1)).save(mockAccountDocument);
        assertEquals(900.0, mockAccountDocument.getBalance());
    }

    @Test
    @DisplayName("paymentProcess - Should return error when amount is null")
    void testPaymentProcessNullAmount() {
        // Arrange
        Double paymentAmount = null;

        // Act
        TestObserver<AccountDocument> testObserver = debitCardService
                .paymentProcess(accountId, paymentAmount)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, never()).findById(anyString());
    }

    @Test
    @DisplayName("paymentProcess - Should return error when amount is zero or negative")
    void testPaymentProcessInvalidAmount() {
        // Arrange
        Double paymentAmount = 0.0;

        // Act
        TestObserver<AccountDocument> testObserver = debitCardService
                .paymentProcess(accountId, paymentAmount)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, never()).findById(anyString());
    }

    @Test
    @DisplayName("paymentProcess - Should return error when account not found")
    void testPaymentProcessAccountNotFound() {
        // Arrange
        Double paymentAmount = 50.0;
        when(store.findById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<AccountDocument> testObserver = debitCardService
                .paymentProcess(accountId, paymentAmount)
                .test();

        // Assert
        testObserver.assertError(AccountNotFoundException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("paymentProcess - Should return error when account has no debit card")
    void testPaymentProcessNoDebitCard() {
        // Arrange
        Double paymentAmount = 50.0;
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));

        // Act
        TestObserver<AccountDocument> testObserver = debitCardService
                .paymentProcess(accountId, paymentAmount)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("paymentProcess - Should return error when debit card is not active")
    void testPaymentProcessDebitCardInactive() {
        // Arrange
        Double paymentAmount = 50.0;
        mockDebitCardDocument.setStatus("INACTIVE");
        mockAccountDocument.setDebitCard(mockDebitCardDocument);
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));

        // Act
        TestObserver<AccountDocument> testObserver = debitCardService
                .paymentProcess(accountId, paymentAmount)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("paymentProcess - Should return error when insufficient balance")
    void testPaymentProcessInsufficientBalance() {
        // Arrange
        Double paymentAmount = 1500.0;
        mockAccountDocument.setDebitCard(mockDebitCardDocument);
        when(store.findById(accountId)).thenReturn(Mono.just(mockAccountDocument));

        // Act
        TestObserver<AccountDocument> testObserver = debitCardService
                .paymentProcess(accountId, paymentAmount)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        verify(store, times(1)).findById(accountId);
    }
}
