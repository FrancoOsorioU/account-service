package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.CreditDebtResponse;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CreditCardValidationPort;
import emeal.nttdata.accountservice.port.CreditDebtValidationPort;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Account validation components coverage")
class AccountValidationComponentsTest {

    @Mock
    private AccountStorePort accountStore;

    @Mock
    private CreditDebtValidationPort creditDebtValidationPort;

    @Mock
    private CreditCardValidationPort creditCardValidationPort;

    @Mock
    private OverdueDebtValidator overdueDebtValidatorMock;

    @Mock
    private CreditCardValidator creditCardValidatorMock;

    @Mock
    private AccountBusinessRuleValidator accountBusinessRuleValidatorMock;

    private AccountBusinessRuleValidator businessRuleValidator;
    private OverdueDebtValidator overdueDebtValidator;
    private CreditCardValidator creditCardValidator;
    private AccountValidationServiceImpl validationService;
    private AccountUpdateValidator updateValidator;

    private AccountRequest request;

    @BeforeEach
    void setUp() {
        businessRuleValidator = new AccountBusinessRuleValidator(accountStore);
        overdueDebtValidator = new OverdueDebtValidator(creditDebtValidationPort);
        creditCardValidator = new CreditCardValidator(creditCardValidationPort);
        validationService = new AccountValidationServiceImpl(
                overdueDebtValidatorMock,
                creditCardValidatorMock,
                accountBusinessRuleValidatorMock
        );
        updateValidator = new AccountUpdateValidator();

        request = new AccountRequest();
        request.setCustomerId("CUS001");
        request.setCustomerType(AccountRequest.CustomerTypeEnum.PERSONAL);
        request.setAccountType(AccountRequest.AccountTypeEnum.SAVINGS);
    }

    @Test
    @DisplayName("AccountBusinessRuleValidator - Should reject savings account for business customer")
    void shouldRejectSavingsForBusinessCustomer() {
        // Arrange
        request.setCustomerType(AccountRequest.CustomerTypeEnum.BUSINESS);

        // Act / Assert
        StepVerifier.create(businessRuleValidator.validate(request))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(accountStore, never()).existsByCustomerIdAndAccountType(anyString(), anyString());
    }

    @Test
    @DisplayName("AccountBusinessRuleValidator - Should reject duplicate savings account for personal customer")
    void shouldRejectDuplicateSavingsAccount() {
        // Arrange
        when(accountStore.existsByCustomerIdAndAccountType("CUS001", GlobalConstants.TIPY_SAVINGS))
                .thenReturn(Mono.just(Boolean.TRUE));

        // Act / Assert
        StepVerifier.create(businessRuleValidator.validate(request))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(accountStore, times(1))
                .existsByCustomerIdAndAccountType("CUS001", GlobalConstants.TIPY_SAVINGS);
    }

    @Test
    @DisplayName("AccountBusinessRuleValidator - Should allow personal checking when account does not exist")
    void shouldAllowPersonalCheckingWhenAccountDoesNotExist() {
        // Arrange
        request.setAccountType(AccountRequest.AccountTypeEnum.CHECKING);
        when(accountStore.existsByCustomerIdAndAccountType("CUS001", GlobalConstants.TIPY_CHECKING))
                .thenReturn(Mono.just(Boolean.FALSE));

        // Act / Assert
        StepVerifier.create(businessRuleValidator.validate(request))
                .verifyComplete();
    }

    @Test
    @DisplayName("AccountBusinessRuleValidator - Should allow business checking without querying uniqueness")
    void shouldAllowBusinessCheckingWithoutUniquenessValidation() {
        // Arrange
        request.setCustomerType(AccountRequest.CustomerTypeEnum.BUSINESS);
        request.setAccountType(AccountRequest.AccountTypeEnum.CHECKING);

        // Act / Assert
        StepVerifier.create(businessRuleValidator.validate(request))
                .verifyComplete();

        verify(accountStore, never()).existsByCustomerIdAndAccountType(anyString(), anyString());
    }

    @Test
    @DisplayName("AccountBusinessRuleValidator - Should reject fixed term account for business customer")
    void shouldRejectFixedTermForBusinessCustomer() {
        // Arrange
        request.setCustomerType(AccountRequest.CustomerTypeEnum.BUSINESS);
        request.setAccountType(AccountRequest.AccountTypeEnum.FIXED_TERM);

        // Act / Assert
        StepVerifier.create(businessRuleValidator.validate(request))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    @DisplayName("OverdueDebtValidator - Should complete when customer has no overdue debt")
    void shouldValidateNoOverdueDebtSuccessfully() {
        // Arrange
        CreditDebtResponse response = CreditDebtResponse.builder()
                .success(Boolean.TRUE)
                .hasExpiredDebt(Boolean.FALSE)
                .build();
        when(creditDebtValidationPort.validateDebt(anyString(), any())).thenReturn(io.reactivex.rxjava3.core.Single.just(response));

        // Act / Assert
        StepVerifier.create(overdueDebtValidator.validate(request))
                .verifyComplete();
    }

    @Test
    @DisplayName("OverdueDebtValidator - Should fail when external validation fails")
    void shouldFailWhenDebtValidationFails() {
        // Arrange
        CreditDebtResponse response = CreditDebtResponse.builder()
                .success(Boolean.FALSE)
                .message("Debt service error")
                .build();
        when(creditDebtValidationPort.validateDebt(anyString(), any())).thenReturn(io.reactivex.rxjava3.core.Single.just(response));

        // Act / Assert
        StepVerifier.create(overdueDebtValidator.validate(request))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    @DisplayName("OverdueDebtValidator - Should fail when customer has overdue debt")
    void shouldFailWhenCustomerHasOverdueDebt() {
        // Arrange
        CreditDebtResponse response = CreditDebtResponse.builder()
                .success(Boolean.TRUE)
                .hasExpiredDebt(Boolean.TRUE)
                .build();
        when(creditDebtValidationPort.validateDebt(anyString(), any())).thenReturn(io.reactivex.rxjava3.core.Single.just(response));

        // Act / Assert
        StepVerifier.create(overdueDebtValidator.validate(request))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    @DisplayName("CreditCardValidator - Should skip validation for non VIP/PYME customer")
    void shouldSkipCreditCardValidationForNonVipCustomer() {
        // Arrange
        request.setCustomerType(AccountRequest.CustomerTypeEnum.PERSONAL);

        // Act / Assert
        StepVerifier.create(creditCardValidator.validate(request))
                .verifyComplete();

        verify(creditCardValidationPort, never()).hasActiveCreditCard(anyString(), anyString());
    }

    @Test
    @DisplayName("CreditCardValidator - Should pass for VIP customer with active credit card")
    void shouldValidateVipCustomerWithActiveCreditCard() {
        // Arrange
        request.setCustomerType(AccountRequest.CustomerTypeEnum.PERSONAL_VIP);
        when(creditCardValidationPort.hasActiveCreditCard(anyString(), eq("CUS001"))).thenReturn(Mono.just(Boolean.TRUE));

        // Act / Assert
        StepVerifier.create(creditCardValidator.validate(request))
                .verifyComplete();
    }

    @Test
    @DisplayName("CreditCardValidator - Should fail for VIP customer without active credit card")
    void shouldFailVipCustomerWithoutActiveCreditCard() {
        // Arrange
        request.setCustomerType(AccountRequest.CustomerTypeEnum.PERSONAL_VIP);
        when(creditCardValidationPort.hasActiveCreditCard(anyString(), eq("CUS001"))).thenReturn(Mono.just(Boolean.FALSE));

        // Act / Assert
        StepVerifier.create(creditCardValidator.validate(request))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    @DisplayName("AccountValidationServiceImpl - Should chain validators successfully")
    void shouldChainValidatorsSuccessfully() {
        // Arrange
        when(overdueDebtValidatorMock.validate(request)).thenReturn(Mono.empty());
        when(creditCardValidatorMock.validate(request)).thenReturn(Mono.empty());
        when(accountBusinessRuleValidatorMock.validate(request)).thenReturn(Mono.empty());

        // Act / Assert
        StepVerifier.create(validationService.validate(request))
                .verifyComplete();

        verify(overdueDebtValidatorMock, times(1)).validate(request);
        verify(creditCardValidatorMock, times(1)).validate(request);
        verify(accountBusinessRuleValidatorMock, times(1)).validate(request);
    }

    @Test
    @DisplayName("AccountValidationServiceImpl - Should stop chain when overdue debt validator fails")
    void shouldStopValidationChainOnFirstFailure() {
        // Arrange
        when(overdueDebtValidatorMock.validate(request)).thenReturn(Mono.error(new BusinessRuleException("stop")));
        when(creditCardValidatorMock.validate(request)).thenReturn(Mono.empty());
        when(accountBusinessRuleValidatorMock.validate(request)).thenReturn(Mono.empty());

        // Act / Assert
        StepVerifier.create(validationService.validate(request))
                .expectError(BusinessRuleException.class)
                .verify();

        verify(overdueDebtValidatorMock, times(1)).validate(request);
        verify(creditCardValidatorMock, times(1)).validate(request);
        verify(accountBusinessRuleValidatorMock, times(1)).validate(request);
    }

    @Test
    @DisplayName("AccountUpdateValidator - Should allow update when customer type is null")
    void shouldAllowUpdateWhenCustomerTypeIsNull() {
        // Arrange
        AccountDocument existing = AccountDocument.builder().holders(List.of("CUS001")).build();
        AccountRequest updateRequest = new AccountRequest();

        // Act / Assert
        updateValidator.validate(existing, updateRequest);
    }

    @Test
    @DisplayName("AccountUpdateValidator - Should reject business account without holders")
    void shouldRejectBusinessAccountWithoutHolders() {
        // Arrange
        AccountDocument existing = AccountDocument.builder().holders(null).build();
        AccountRequest updateRequest = new AccountRequest();
        updateRequest.setCustomerType(AccountRequest.CustomerTypeEnum.BUSINESS);

        // Act / Assert
        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> updateValidator.validate(existing, updateRequest)
        );
    }

    @Test
    @DisplayName("AccountUpdateValidator - Should allow business account with holders")
    void shouldAllowBusinessAccountWithHolders() {
        // Arrange
        AccountDocument existing = AccountDocument.builder().holders(List.of("CUS001")).build();
        AccountRequest updateRequest = new AccountRequest();
        updateRequest.setCustomerType(AccountRequest.CustomerTypeEnum.BUSINESS);
        updateRequest.setHolders(List.of("CUS001", "CUS002"));

        // Act / Assert
        updateValidator.validate(existing, updateRequest);
    }

    @Test
    @DisplayName("AccountUpdateValidator - Should reject personal account with multiple holders")
    void shouldRejectPersonalAccountWithMultipleHolders() {
        // Arrange
        AccountDocument existing = AccountDocument.builder().holders(List.of("CUS001", "CUS002")).build();
        AccountRequest updateRequest = new AccountRequest();
        updateRequest.setCustomerType(AccountRequest.CustomerTypeEnum.PERSONAL);

        // Act / Assert
        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> updateValidator.validate(existing, updateRequest)
        );
    }
}
