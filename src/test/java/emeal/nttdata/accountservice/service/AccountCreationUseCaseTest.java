package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.port.AccountCachePort;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CustomerValidationPort;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountCreationUseCase Test Suite")
class AccountCreationUseCaseTest {

    @Mock
    private AccountStorePort store;

    @Mock
    private AccountCachePort cachePort;

    @Mock
    private AccountMapper mapper;

    @Mock
    private AccountValidationService validationService;

    @Mock
    private AccountNumberGenerator numberGenerator;

    @Mock
    private CustomerValidationPort customerValidationPort;

    @InjectMocks
    private AccountCreationUseCase accountCreationUseCase;

    private AccountRequest request;
    private AccountDocument accountDocument;
    private AccountResponse accountResponse;

    @BeforeEach
    void setUp() {
        request = new AccountRequest();
        request.setCustomerId("CUS001");
        request.setAccountType(AccountRequest.AccountTypeEnum.SAVINGS);
        request.setCurrency(AccountRequest.CurrencyEnum.PEN);
        request.setBalance(500.0);

        accountDocument = AccountDocument.builder()
                .id("ACC001")
                .customerId("CUS001")
                .accountNumber("001-123456789")
                .balance(500.0)
                .build();

        accountResponse = new AccountResponse();
        accountResponse.setId("ACC001");
        accountResponse.setCustomerId("CUS001");
        accountResponse.setAccountNumber("001-123456789");
        accountResponse.setBalance(500.0);
    }

    @Test
    @DisplayName("create - Should create account successfully and auto assign holder for business customer")
    void shouldCreateAccountForBusinessCustomerSuccessfully() {
        // Arrange
        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .customerId("CUS001")
                .customerType("BUSINESS")
                .build();

        when(customerValidationPort.validateCustomer(any(), any())).thenReturn(Single.just(customerResponse));
        when(validationService.validate(request)).thenReturn(Mono.empty());
        when(numberGenerator.generate()).thenReturn("001-123456789");
        when(mapper.toDocument(request, "001-123456789")).thenReturn(accountDocument);
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));
        when(cachePort.save(accountDocument)).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountCreationUseCase.create(request).test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        testObserver.assertValue(accountResponse);

        verify(customerValidationPort, times(1)).validateCustomer(any(), any());
        verify(mapper, times(1)).addCustomerType(request, "BUSINESS");
        verify(mapper, times(1)).addHolders(eq(request), eq(List.of("CUS001")));
        verify(validationService, times(1)).validate(request);
        verify(numberGenerator, times(1)).generate();
        verify(store, times(1)).save(accountDocument);
        verify(cachePort, times(1)).save(accountDocument);
    }

    @Test
    @DisplayName("create - Should preserve existing holders for personal customer")
    void shouldCreateAccountPreservingExistingHolders() {
        // Arrange
        request.setCustomerType(AccountRequest.CustomerTypeEnum.PERSONAL);
        request.setHolders(List.of("CUS001"));

        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.TRUE)
                .customerId("CUS001")
                .customerType("PERSONAL")
                .build();

        when(customerValidationPort.validateCustomer(any(), any())).thenReturn(Single.just(customerResponse));
        when(validationService.validate(request)).thenReturn(Mono.empty());
        when(numberGenerator.generate()).thenReturn("001-123456789");
        when(mapper.toDocument(request, "001-123456789")).thenReturn(accountDocument);
        when(store.save(accountDocument)).thenReturn(Mono.just(accountDocument));
        when(cachePort.save(accountDocument)).thenReturn(Mono.empty());
        when(mapper.toResponse(accountDocument)).thenReturn(accountResponse);

        // Act
        TestObserver<AccountResponse> testObserver = accountCreationUseCase.create(request).test();

        // Assert
        testObserver.assertComplete();
        testObserver.assertNoErrors();
        verify(mapper, times(1)).addCustomerType(request, "PERSONAL");
        verify(mapper, times(1)).addHolders(eq(request), eq(List.of("CUS001")));
    }

    @Test
    @DisplayName("create - Should return error when customer validation fails")
    void shouldReturnErrorWhenCustomerValidationFails() {
        // Arrange
        CustomerResponseEvent customerResponse = CustomerResponseEvent.builder()
                .success(Boolean.FALSE)
                .message("Customer does not exist")
                .build();

        when(customerValidationPort.validateCustomer(any(), any())).thenReturn(Single.just(customerResponse));

        // Act
        TestObserver<AccountResponse> testObserver = accountCreationUseCase.create(request).test();

        // Assert
        testObserver.assertError(throwable ->
                throwable instanceof BusinessRuleException
                        && "Customer does not exist".equals(throwable.getMessage()));
        verify(validationService, never()).validate(request);
        verify(store, never()).save(any(AccountDocument.class));
        verify(cachePort, never()).save(any(AccountDocument.class));
    }
}
