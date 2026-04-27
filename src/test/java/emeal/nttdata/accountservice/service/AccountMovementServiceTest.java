package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.document.DebitCardDocument;
import emeal.nttdata.accountservice.dto.ThirdPartyCreditPaymentEvent;
import emeal.nttdata.accountservice.dto.TransactionRequest;
import emeal.nttdata.accountservice.exception.AccountNotFoundException;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.AccountMovementRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.model.DebitCardPaymentRequest;
import emeal.nttdata.accountservice.model.ThirdPartyCreditPaymentRequest;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CreditPaymentPort;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountMovementService Test Suite")
class AccountMovementServiceTest {

    @Mock
    private AccountStorePort store;

    @Mock
    private AccountMapper mapper;

    @Mock
    private TransactionPublisherPort transactionPublisher;

    @Mock
    private CreditPaymentPort creditPaymentPort;

    @Mock
    private AccountTypeRuleResolver accountTypeRuleResolver;

    @Mock
    private AccountMovementTracker movementTracker;

    @InjectMocks
    private AccountMovementService accountMovementService;

    private String accountId;
    private AccountDocument accountDocument;
    private AccountResponse accountResponse;
    private AccountMovementRequest movementRequest;
    private DebitCardPaymentRequest debitCardRequest;
    private ThirdPartyCreditPaymentRequest creditPaymentRequest;

    @BeforeEach
    void setUp() {
        accountId = "ACC123";

        accountDocument = AccountDocument.builder()
                .id(accountId)
                .customerId("CUS001")
                .accountNumber("001-123456789")
                .balance(1000.0)
                .status(GlobalConstants.STT_ACTIV)
                .accountType(GlobalConstants.TIPY_SAVINGS)
                .build();

        accountResponse = new AccountResponse();
        accountResponse.setId(accountId);
        accountResponse.setAccountNumber("001-123456789");
        accountResponse.setCustomerId("CUS001");
        accountResponse.setBalance(1000.0);

        movementRequest = new AccountMovementRequest();
        movementRequest.setAmount(100.0);
        movementRequest.setDescription("Test movement");

        debitCardRequest = new DebitCardPaymentRequest();
        debitCardRequest.setAmount(50.0);
        debitCardRequest.setCardNumber("4532-1234-5678-9012");
        debitCardRequest.setDescription("Debit card payment");

        creditPaymentRequest = new ThirdPartyCreditPaymentRequest();
        creditPaymentRequest.setAmount(200.0);
        creditPaymentRequest.setCreditId("CREDIT123");
        creditPaymentRequest.setDescription("Credit payment");
    }

    @Test
    @DisplayName("payThirdPartyCredit - Should return account response when payment is successful")
    void shouldPayThirdPartyCreditSuccessfully() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));
        when(creditPaymentPort.requestPayment(any(ThirdPartyCreditPaymentEvent.class))).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payThirdPartyCredit(accountId, creditPaymentRequest, "CORR123")
                .test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(accountResponse);

        ArgumentCaptor<ThirdPartyCreditPaymentEvent> eventCaptor =
                ArgumentCaptor.forClass(ThirdPartyCreditPaymentEvent.class);

        verify(store, times(1)).findById(accountId);
        verify(creditPaymentPort, times(1)).requestPayment(eventCaptor.capture());
        verify(mapper, times(1)).toResponse(accountDocument);

        ThirdPartyCreditPaymentEvent event = eventCaptor.getValue();
        assertAll(
                () -> assertEquals("CORR123", event.getCorrelationId()),
                () -> assertEquals(accountId, event.getAccountId()),
                () -> assertEquals(accountDocument.getCustomerId(), event.getCustomerId()),
                () -> assertEquals(creditPaymentRequest.getCreditId(), event.getCreditId()),
                () -> assertEquals(creditPaymentRequest.getAmount(), event.getAmount()),
                () -> assertEquals(creditPaymentRequest.getDescription(), event.getDescription()),
                () -> assertNotNull(event.getCreatedAt()),
                () -> assertNotNull(Instant.from(event.getCreatedAt()))
        );
    }

    @Test
    @DisplayName("payThirdPartyCredit - Should return error when account not found")
    void shouldReturnErrorWhenAccountIsNotFound() {
        // Arrange
        when(store.findById(accountId)).thenReturn(Mono.empty());

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payThirdPartyCredit(accountId, creditPaymentRequest, "CORR123")
                .test();

        // Assert
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        testObserver.assertError(throwable ->
                throwable instanceof AccountNotFoundException
                        && throwable.getMessage().contains(accountId));

        verify(store, times(1)).findById(accountId);
        verify(creditPaymentPort, never()).requestPayment(any(ThirdPartyCreditPaymentEvent.class));
        verify(mapper, never()).toResponse(any(AccountDocument.class));
    }

    @Test
    @DisplayName("payThirdPartyCredit - Should return error when insufficient balance")
    void shouldReturnErrorWhenBalanceIsInsufficient() {
        // Arrange
        accountDocument.setBalance(100.0);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payThirdPartyCredit(accountId, creditPaymentRequest, "CORR123")
                .test();

        // Assert
        testObserver.assertNotComplete();
        testObserver.assertNoValues();
        testObserver.assertError(throwable ->
                throwable instanceof BusinessRuleException
                        && "Saldo insuficiente".equals(throwable.getMessage()));

        verify(store, times(1)).findById(accountId);
        verify(creditPaymentPort, never()).requestPayment(any(ThirdPartyCreditPaymentEvent.class));
        verify(mapper, never()).toResponse(any(AccountDocument.class));
    }

    @Test
    @DisplayName("payWithDebitCard - Should return account response when payment is successful")
    void shouldPayWithDebitCardSuccessfully() {
        // Arrange
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber(debitCardRequest.getCardNumber());
        debitCard.setStatus(GlobalConstants.STT_ACTIV);
        accountDocument.setDebitCard(debitCard);

        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));
        when(transactionPublisher.publish(any(TransactionRequest.class))).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payWithDebitCard(accountId, debitCardRequest)
                .test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(accountResponse);
        assertEquals(950.0, accountDocument.getBalance());

        verify(store, times(1)).findById(accountId);
        verify(store, times(1)).save(accountDocument);
        verify(transactionPublisher, times(1)).publish(any(TransactionRequest.class));
        verify(mapper, times(1)).toResponse(accountDocument);
    }

    @Test
    @DisplayName("payWithDebitCard - Should use default description when request description is null")
    void shouldUseDefaultDescriptionWhenPayingWithDebitCard() {
        // Arrange
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber(debitCardRequest.getCardNumber());
        debitCard.setStatus(GlobalConstants.STT_ACTIV);
        accountDocument.setDebitCard(debitCard);
        debitCardRequest.setDescription(null);

        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));
        when(transactionPublisher.publish(any(TransactionRequest.class))).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payWithDebitCard(accountId, debitCardRequest)
                .test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();

        ArgumentCaptor<TransactionRequest> transactionCaptor =
                ArgumentCaptor.forClass(TransactionRequest.class);
        verify(transactionPublisher).publish(transactionCaptor.capture());
        assertEquals(GlobalConstants.MSJ_PAY_CREDIT_CARD, transactionCaptor.getValue().getDescription());
    }

    @Test
    @DisplayName("payWithDebitCard - Should return error when amount is invalid")
    void shouldReturnErrorWhenDebitCardAmountIsInvalid() {
        // Arrange
        accountDocument.setDebitCard(new DebitCardDocument());
        debitCardRequest.setAmount(0.0);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payWithDebitCard(accountId, debitCardRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
        verify(store, never()).save(any(AccountDocument.class));
    }

    @Test
    @DisplayName("payWithDebitCard - Should return error when account is inactive")
    void shouldReturnErrorWhenDebitCardAccountIsInactive() {
        // Arrange
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber(debitCardRequest.getCardNumber());
        debitCard.setStatus(GlobalConstants.STT_ACTIV);
        accountDocument.setDebitCard(debitCard);
        accountDocument.setStatus("INACTIVE");
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payWithDebitCard(accountId, debitCardRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("payWithDebitCard - Should return error when debit card is inactive")
    void shouldReturnErrorWhenDebitCardIsInactive() {
        // Arrange
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber(debitCardRequest.getCardNumber());
        debitCard.setStatus("INACTIVE");
        accountDocument.setDebitCard(debitCard);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payWithDebitCard(accountId, debitCardRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("payWithDebitCard - Should return error when card number does not match")
    void shouldReturnErrorWhenDebitCardNumberDoesNotMatch() {
        // Arrange
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber("9999-0000-0000-0000");
        debitCard.setStatus(GlobalConstants.STT_ACTIV);
        accountDocument.setDebitCard(debitCard);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payWithDebitCard(accountId, debitCardRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("payWithDebitCard - Should return error when balance is insufficient")
    void shouldReturnErrorWhenDebitCardBalanceIsInsufficient() {
        // Arrange
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setCardNumber(debitCardRequest.getCardNumber());
        debitCard.setStatus(GlobalConstants.STT_ACTIV);
        accountDocument.setDebitCard(debitCard);
        accountDocument.setBalance(10.0);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .payWithDebitCard(accountId, debitCardRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("withdrawFromAccount - Should return account response when withdrawal is successful")
    void shouldWithdrawFromAccountSuccessfully() {
        // Arrange
        AccountTypeRuleStrategy strategy = mock(AccountTypeRuleStrategy.class);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));
        when(movementTracker.resolveCurrentMonthMovements(accountDocument)).thenReturn(2);
        when(accountTypeRuleResolver.resolve(GlobalConstants.TIPY_SAVINGS)).thenReturn(strategy);
        when(strategy.calculateWithdrawFee(accountDocument, 2)).thenReturn(10.0);
        doNothing().when(strategy).validateWithdraw(accountDocument, 2);
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));
        when(transactionPublisher.publish(any(TransactionRequest.class))).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .withdrawFromAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(accountResponse);
        assertEquals(890.0, accountDocument.getBalance());

        verify(store, times(1)).findById(accountId);
        verify(movementTracker, times(1)).resolveCurrentMonthMovements(accountDocument);
        verify(accountTypeRuleResolver, times(2)).resolve(GlobalConstants.TIPY_SAVINGS);
        verify(strategy, times(1)).calculateWithdrawFee(accountDocument, 2);
        verify(strategy, times(1)).validateWithdraw(accountDocument, 2);
        verify(movementTracker, times(1)).registerMovement(accountDocument);
        verify(store, times(1)).save(accountDocument);
        verify(transactionPublisher, times(1)).publish(any(TransactionRequest.class));
    }

    @Test
    @DisplayName("withdrawFromAccount - Should return error when account is not active")
    void shouldReturnErrorWhenWithdrawAccountIsInactive() {
        // Arrange
        accountDocument.setStatus("INACTIVE");
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .withdrawFromAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
        verify(store, never()).save(any(AccountDocument.class));
    }

    @Test
    @DisplayName("withdrawFromAccount - Should return error when request amount is invalid")
    void shouldReturnErrorWhenWithdrawAmountIsInvalid() {
        // Arrange
        movementRequest.setAmount(0.0);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .withdrawFromAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("withdrawFromAccount - Should return error when account type is invalid")
    void shouldReturnErrorWhenWithdrawAccountTypeIsInvalid() {
        // Arrange
        accountDocument.setAccountType(null);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .withdrawFromAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("withdrawFromAccount - Should return error when balance is insufficient after fee")
    void shouldReturnErrorWhenWithdrawBalanceIsInsufficient() {
        // Arrange
        AccountTypeRuleStrategy strategy = mock(AccountTypeRuleStrategy.class);
        accountDocument.setBalance(90.0);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));
        when(movementTracker.resolveCurrentMonthMovements(accountDocument)).thenReturn(1);
        when(accountTypeRuleResolver.resolve(GlobalConstants.TIPY_SAVINGS)).thenReturn(strategy);
        when(strategy.calculateWithdrawFee(accountDocument, 1)).thenReturn(10.0);
        doNothing().when(strategy).validateWithdraw(accountDocument, 1);

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .withdrawFromAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
        verify(store, never()).save(any(AccountDocument.class));
    }

    @Test
    @DisplayName("depositToAccount - Should return account response when deposit is successful")
    void shouldDepositToAccountSuccessfully() {
        // Arrange
        accountDocument.setBalance(null);
        movementRequest.setDescription(null);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));
        when(transactionPublisher.publish(any(TransactionRequest.class))).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(accountResponse);
        assertEquals(100.0, accountDocument.getBalance());

        ArgumentCaptor<TransactionRequest> transactionCaptor =
                ArgumentCaptor.forClass(TransactionRequest.class);
        verify(transactionPublisher, times(1)).publish(transactionCaptor.capture());
        verify(movementTracker, times(1)).registerMovement(accountDocument);
        assertEquals(GlobalConstants.MSJ_DEPOSIT, transactionCaptor.getValue().getDescription());
    }

    @Test
    @DisplayName("depositToAccount - Should return error when amount is missing")
    void shouldReturnErrorWhenDepositAmountIsMissing() {
        // Arrange
        movementRequest.setAmount(null);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
        verify(store, never()).save(any(AccountDocument.class));
    }

    @Test
    @DisplayName("depositToAccount - Should return error when amount is less than or equal to zero")
    void shouldReturnErrorWhenDepositAmountIsInvalid() {
        // Arrange
        movementRequest.setAmount(0.0);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("depositToAccount - Should return error when account is cancelled")
    void shouldReturnErrorWhenDepositAccountIsCancelled() {
        // Arrange
        accountDocument.setStatus(GlobalConstants.STT_CANCEL);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("depositToAccount - Should return error when fixed term allowed day is not configured")
    void shouldReturnErrorWhenFixedTermAllowedDayIsMissing() {
        // Arrange
        accountDocument.setAccountType(AccountResponse.AccountTypeEnum.FIXED_TERM.name());
        accountDocument.setAllowedMovementDay(null);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("depositToAccount - Should return error when fixed term movement day does not match")
    void shouldReturnErrorWhenFixedTermDayDoesNotMatch() {
        // Arrange
        int today = LocalDate.now().getDayOfMonth();
        int differentDay = today == 1 ? 2 : 1;
        accountDocument.setAccountType(AccountResponse.AccountTypeEnum.FIXED_TERM.name());
        accountDocument.setAllowedMovementDay(differentDay);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("depositToAccount - Should return error when fixed term already has one movement")
    void shouldReturnErrorWhenFixedTermAlreadyHasMovement() {
        // Arrange
        accountDocument.setAccountType(AccountResponse.AccountTypeEnum.FIXED_TERM.name());
        accountDocument.setAllowedMovementDay(LocalDate.now().getDayOfMonth());
        accountDocument.setCurrentMonthMovements(1);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertError(BusinessRuleException.class);
        verify(store, times(1)).findById(accountId);
    }

    @Test
    @DisplayName("depositToAccount - Should allow fixed term deposit on configured day")
    void shouldDepositToFixedTermAccountOnConfiguredDay() {
        // Arrange
        accountDocument.setAccountType(AccountResponse.AccountTypeEnum.FIXED_TERM.name());
        accountDocument.setAllowedMovementDay(LocalDate.now().getDayOfMonth());
        accountDocument.setCurrentMonthMovements(0);
        when(store.findById(accountId)).thenReturn(Mono.just(accountDocument));
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));
        when(transactionPublisher.publish(any(TransactionRequest.class))).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountMovementService
                .depositToAccount(accountId, movementRequest)
                .test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(store, times(1)).save(accountDocument);
        verify(transactionPublisher, times(1)).publish(any(TransactionRequest.class));
    }
}
