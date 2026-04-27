package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.document.DebitCardDocument;
import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.dto.LinkDebitCardEvent;
import emeal.nttdata.accountservice.dto.LinkDebitCardResponseEvent;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CustomerValidationPort;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("YankiDebitCardValidationServiceImpl Test Suite")
class YankiDebitCardValidationServiceImplTest {

    @Mock
    private AccountStorePort accountStore;

    @Mock
    private CustomerValidationPort customerValidationPort;

    @InjectMocks
    private YankiDebitCardValidationServiceImpl service;

    private AccountDocument accountDocument;
    private LinkDebitCardEvent event;

    @BeforeEach
    void setUp() {
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber("4532-1234-5678-9012");
        debitCard.setStatus(GlobalConstants.STT_ACTIV);

        accountDocument = AccountDocument.builder()
                .id("ACC001")
                .customerId("CUS001")
                .balance(200.0)
                .debitCard(debitCard)
                .build();

        event = LinkDebitCardEvent.builder()
                .debitCardNumber("4532-1234-5678-9012")
                .documentNumber("DOC123")
                .flagPay(Boolean.TRUE)
                .amount(50.0)
                .build();
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should validate debit card successfully")
    void shouldValidateDebitCardSuccessfully() {
        // Arrange
        CustomerResponseEvent response = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .documentNumber("DOC123")
                .build();

        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(response));

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(result ->
                Boolean.TRUE.equals(result.getSuccess())
                        && "ACC001".equals(result.getLinkedAccountId()));
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should return error when card is not found")
    void shouldReturnErrorWhenCardIsNotFound() {
        // Arrange
        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.empty());

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertValue(result ->
                Boolean.FALSE.equals(result.getSuccess())
                        && "Debit card not found".equals(result.getMessage()));
        testObserver.assertComplete();
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should return error when account has no debit card")
    void shouldReturnErrorWhenAccountHasNoDebitCard() {
        // Arrange
        accountDocument.setDebitCard(null);
        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertValue(result ->
                Boolean.FALSE.equals(result.getSuccess())
                        && "Account has no debit card associated".equals(result.getMessage()));
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should return error when payment balance is insufficient")
    void shouldReturnErrorWhenBalanceIsInsufficient() {
        // Arrange
        accountDocument.setBalance(10.0);
        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertValue(result ->
                Boolean.FALSE.equals(result.getSuccess())
                        && "Insufficient balance for payment".equals(result.getMessage()));
        testObserver.assertComplete();
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should return error when debit card is inactive")
    void shouldReturnErrorWhenDebitCardIsInactive() {
        // Arrange
        accountDocument.getDebitCard().setStatus("INACTIVE");
        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertValue(result ->
                Boolean.FALSE.equals(result.getSuccess())
                        && "Debit card is not active".equals(result.getMessage()));
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should return error when customer validation fails")
    void shouldReturnErrorWhenCustomerValidationFails() {
        // Arrange
        CustomerResponseEvent response = CustomerResponseEvent.builder()
                .success(Boolean.FALSE)
                .message("Customer not found")
                .build();

        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(response));

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertValue(result ->
                Boolean.FALSE.equals(result.getSuccess())
                        && result.getMessage().contains("Customer validation failed"));
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should return error when document does not match account owner")
    void shouldReturnErrorWhenDocumentDoesNotMatch() {
        // Arrange
        CustomerResponseEvent response = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .documentNumber("OTHER_DOC")
                .build();

        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(response));

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertValue(result ->
                Boolean.FALSE.equals(result.getSuccess())
                        && "Customer does not match account owner".equals(result.getMessage()));
    }

    @Test
    @DisplayName("validateLinkDebitCard - Should skip balance validation when flagPay is false")
    void shouldSkipBalanceValidationWhenFlagPayIsFalse() {
        // Arrange
        event.setFlagPay(Boolean.FALSE);
        accountDocument.setBalance(0.0);
        CustomerResponseEvent response = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .documentNumber("DOC123")
                .build();

        when(accountStore.findByDebitCardNumber(event.getDebitCardNumber())).thenReturn(Mono.just(accountDocument));
        when(customerValidationPort.validateCustomer(anyString(), any())).thenReturn(Single.just(response));

        // Act
        TestObserver<LinkDebitCardResponseEvent> testObserver =
                service.validateLinkDebitCard("CORR001", event).test();

        // Assert
        testObserver.assertValue(result ->
                Boolean.TRUE.equals(result.getSuccess())
                        && "ACC001".equals(result.getLinkedAccountId()));
    }
}
