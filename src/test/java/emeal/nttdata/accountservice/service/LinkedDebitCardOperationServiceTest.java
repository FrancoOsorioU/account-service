package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.document.DebitCardDocument;
import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.accountservice.dto.enumType.LinkedAccountOperationType;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CustomerValidationPort;
import emeal.nttdata.accountservice.service.strategy.LinkedCreditStrategy;
import emeal.nttdata.accountservice.service.strategy.LinkedDebitCardOperationStrategyResolver;
import emeal.nttdata.accountservice.service.strategy.LinkedDebitStrategy;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.observers.TestObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("LinkedDebitCardOperationService Test Suite")
class LinkedDebitCardOperationServiceTest {

    @Mock
    private AccountStorePort store;

    @Mock
    private CustomerValidationPort customerValidationPort;

    @Mock
    private LinkedDebitCardOperationStrategyResolver strategyResolver;

    @InjectMocks
    private LinkedDebitCardOperationService service;

    private AccountDocument accountDocument;
    private LinkedDebitCardOperationEvent event;

    @BeforeEach
    void setUp() {
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber("4532-1234-5678-9012");
        debitCard.setStatus(GlobalConstants.STT_ACTIV);

        accountDocument = AccountDocument.builder()
                .id("ACC001")
                .customerId("CUS001")
                .balance(100.0)
                .debitCard(debitCard)
                .build();

        event = LinkedDebitCardOperationEvent.builder()
                .debitCardNumber("4532-1234-5678-9012")
                .documentNumber("DOC123")
                .amount(25.0)
                .operationType(LinkedAccountOperationType.CREDIT)
                .build();
    }

    @Test
    @DisplayName("process - Should process linked credit operation successfully")
    void shouldProcessLinkedCreditOperationSuccessfully() {
        // Arrange
        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .documentNumber("DOC123")
                .build();

        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(customerResponse));
        when(strategyResolver.resolve(LinkedAccountOperationType.CREDIT))
                .thenReturn(Optional.of(new LinkedCreditStrategy()));
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(response ->
                Boolean.TRUE.equals(response.getSuccess())
                        && "ACC001".equals(response.getLinkedAccountId())
                        && response.getResultingBalance().equals(125.0));

        verify(store, times(1)).findByDebitCardNumber(event.getDebitCardNumber());
        verify(store, times(1)).save(accountDocument);
    }

    @Test
    @DisplayName("process - Should return error when debit card is not found")
    void shouldReturnErrorWhenDebitCardIsNotFound() {
        // Arrange
        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.empty());

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertValue(response ->
                Boolean.FALSE.equals(response.getSuccess())
                        && "Debit card not found".equals(response.getMessage()));
        verify(customerValidationPort, never()).validateCustomer(anyString(), any());
    }

    @Test
    @DisplayName("process - Should return error when account has no debit card associated")
    void shouldReturnErrorWhenAccountHasNoDebitCard() {
        // Arrange
        accountDocument.setDebitCard(null);
        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertValue(response ->
                Boolean.FALSE.equals(response.getSuccess())
                        && "Account has no debit card associated".equals(response.getMessage()));
    }

    @Test
    @DisplayName("process - Should return error when debit card is inactive")
    void shouldReturnErrorWhenDebitCardIsInactive() {
        // Arrange
        accountDocument.getDebitCard().setStatus("INACTIVE");
        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertValue(response ->
                Boolean.FALSE.equals(response.getSuccess())
                        && "Debit card is not active".equals(response.getMessage()));
    }

    @Test
    @DisplayName("process - Should return error when customer validation fails")
    void shouldReturnErrorWhenCustomerValidationFails() {
        // Arrange
        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.FALSE)
                .message("Customer not found")
                .build();

        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(customerResponse));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertValue(response ->
                Boolean.FALSE.equals(response.getSuccess())
                        && response.getMessage().contains("Customer validation failed"));
    }

    @Test
    @DisplayName("process - Should return error when customer document does not match")
    void shouldReturnErrorWhenCustomerDocumentDoesNotMatch() {
        // Arrange
        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .documentNumber("OTHER_DOC")
                .build();

        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(customerResponse));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertValue(response ->
                Boolean.FALSE.equals(response.getSuccess())
                        && "Customer does not match account owner".equals(response.getMessage()));
    }

    @Test
    @DisplayName("process - Should return error when operation type is unsupported")
    void shouldReturnErrorWhenOperationTypeIsUnsupported() {
        // Arrange
        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .documentNumber("DOC123")
                .build();

        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(customerResponse));
        when(strategyResolver.resolve(LinkedAccountOperationType.CREDIT)).thenReturn(Optional.empty());

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertValue(response ->
                Boolean.FALSE.equals(response.getSuccess())
                        && "Unsupported operation type".equals(response.getMessage()));
        verify(store, never()).save(any(AccountDocument.class));
    }

    @Test
    @DisplayName("process - Should return error response when debit strategy fails by insufficient balance")
    void shouldReturnErrorResponseWhenDebitStrategyFails() {
        // Arrange
        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .documentNumber("DOC123")
                .build();
        event.setOperationType(LinkedAccountOperationType.DEBIT);
        event.setAmount(1000.0);

        when(store.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(customerResponse));
        when(strategyResolver.resolve(LinkedAccountOperationType.DEBIT))
                .thenReturn(Optional.of(new LinkedDebitStrategy()));
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<LinkedDebitCardOperationResponseEvent> testObserver =
                service.process("CORR001", event).test();

        // Assert
        testObserver.assertValue(response -> {
            assertEquals(Boolean.FALSE, response.getSuccess());
            return response.getMessage().contains("Insufficient balance");
        });
        verify(store, times(1)).save(accountDocument);
    }
}
