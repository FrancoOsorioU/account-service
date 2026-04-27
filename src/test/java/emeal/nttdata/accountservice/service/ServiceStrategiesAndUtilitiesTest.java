package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.enumType.LinkedAccountOperationType;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.service.strategy.AbstractAccountTypeRuleStrategy;
import emeal.nttdata.accountservice.service.strategy.AccountTypeRuleResolver;
import emeal.nttdata.accountservice.service.strategy.AccountTypeRuleStrategy;
import emeal.nttdata.accountservice.service.strategy.CheckingAccountRuleStrategy;
import emeal.nttdata.accountservice.service.strategy.FixedTermAccountRuleStrategy;
import emeal.nttdata.accountservice.service.strategy.LinkedCreditStrategy;
import emeal.nttdata.accountservice.service.strategy.LinkedDebitCardOperationStrategyResolver;
import emeal.nttdata.accountservice.service.strategy.LinkedDebitStrategy;
import emeal.nttdata.accountservice.service.strategy.LinkedReverseDebitStrategy;
import emeal.nttdata.accountservice.service.strategy.SavingsAccountRuleStrategy;
import emeal.nttdata.accountservice.service.support.AccountMovementTracker;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Strategies and utilities coverage")
class ServiceStrategiesAndUtilitiesTest {

    private final AccountMovementTracker tracker = new AccountMovementTracker();
    private final SavingsAccountRuleStrategy savingsStrategy = new SavingsAccountRuleStrategy();
    private final CheckingAccountRuleStrategy checkingStrategy = new CheckingAccountRuleStrategy();
    private final FixedTermAccountRuleStrategy fixedTermStrategy = new FixedTermAccountRuleStrategy();
    private final LinkedDebitStrategy linkedDebitStrategy = new LinkedDebitStrategy();
    private final LinkedCreditStrategy linkedCreditStrategy = new LinkedCreditStrategy();
    private final LinkedReverseDebitStrategy linkedReverseDebitStrategy = new LinkedReverseDebitStrategy();

    @Test
    @DisplayName("AccountMovementTracker - Should resolve and register movements correctly")
    void shouldResolveAndRegisterMovementsCorrectly() {
        AccountDocument account = new AccountDocument();
        LocalDate today = LocalDate.now();

        account.setMovementMonth(today.getMonthValue());
        account.setMovementYear(today.getYear());
        account.setCurrentMonthMovements(3);
        assertEquals(3, tracker.resolveCurrentMonthMovements(account));

        account.setMovementMonth(today.minusMonths(1).getMonthValue());
        account.setMovementYear(today.minusMonths(1).getYear());
        assertEquals(0, tracker.resolveCurrentMonthMovements(account));

        tracker.registerMovement(account);
        assertEquals(1, account.getCurrentMonthMovements());
        assertEquals(today.getMonthValue(), account.getMovementMonth());
        assertEquals(today.getYear(), account.getMovementYear());

        tracker.registerMovement(account);
        assertEquals(2, account.getCurrentMonthMovements());
    }

    @Test
    @DisplayName("AbstractAccountTypeRuleStrategy - Should calculate fee correctly")
    void shouldCalculateWithdrawFeeCorrectly() {
        AccountDocument account = new AccountDocument();
        account.setMaxFreeTransactions(2);
        account.setTransactionFee(5.0);

        AbstractAccountTypeRuleStrategy strategy = new AbstractAccountTypeRuleStrategy() {
            @Override
            public String supports() {
                return "TEST";
            }

            @Override
            public void validateTransferDeposit(AccountDocument account, int currentMovements) {
            }

            @Override
            public void validateWithdraw(AccountDocument account, int currentMovements) {
            }
        };

        assertEquals(0.0, strategy.calculateWithdrawFee(account, 1));
        assertEquals(5.0, strategy.calculateWithdrawFee(account, 2));

        account.setMaxFreeTransactions(null);
        assertEquals(0.0, strategy.calculateWithdrawFee(account, 10));

        account.setMaxFreeTransactions(-1);
        account.setTransactionFee(1.0);
        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> strategy.calculateWithdrawFee(account, 1)
        );
    }

    @Test
    @DisplayName("SavingsAccountRuleStrategy - Should validate movement limit")
    void shouldValidateSavingsMovementLimit() {
        AccountDocument account = new AccountDocument();
        account.setMonthlyMovementLimit(2);

        assertEquals(GlobalConstants.TIPY_SAVINGS, savingsStrategy.supports());
        savingsStrategy.validateTransferDeposit(account, 1);
        savingsStrategy.validateWithdraw(account, 1);

        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> savingsStrategy.validateTransferDeposit(account, 2)
        );

        account.setMonthlyMovementLimit(-1);
        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> savingsStrategy.validateWithdraw(account, 0)
        );
    }

    @Test
    @DisplayName("CheckingAccountRuleStrategy - Should validate maintenance fee")
    void shouldValidateCheckingMaintenanceFee() {
        AccountDocument account = new AccountDocument();
        account.setMaintenanceFee(10.0);

        assertEquals(GlobalConstants.TIPY_CHECKING, checkingStrategy.supports());
        checkingStrategy.validateTransferDeposit(account, 0);
        checkingStrategy.validateWithdraw(account, 0);

        account.setMaintenanceFee(-1.0);
        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> checkingStrategy.validateTransferDeposit(account, 0)
        );
    }

    @Test
    @DisplayName("FixedTermAccountRuleStrategy - Should validate deposit and withdraw rules")
    void shouldValidateFixedTermRules() {
        AccountDocument account = new AccountDocument();
        account.setAllowedMovementDay(LocalDate.now().getDayOfMonth());

        assertEquals(GlobalConstants.TIPY_FIXED_TERM, fixedTermStrategy.supports());
        fixedTermStrategy.validateTransferDeposit(account, 0);
        fixedTermStrategy.validateWithdraw(account, 0);

        account.setCurrentMonthMovements(1);
        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> fixedTermStrategy.validateTransferDeposit(account, 1)
        );

        account.setAllowedMovementDay(0);
        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> fixedTermStrategy.validateWithdraw(account, 0)
        );
    }

    @Test
    @DisplayName("AccountTypeRuleResolver - Should resolve supported strategy and fail for unsupported")
    void shouldResolveAccountTypeStrategy() {
        AccountTypeRuleResolver resolver = new AccountTypeRuleResolver(List.of(savingsStrategy, checkingStrategy));

        AccountTypeRuleStrategy resolved = resolver.resolve(GlobalConstants.TIPY_SAVINGS);
        assertEquals(savingsStrategy, resolved);

        org.junit.jupiter.api.Assertions.assertThrows(
                BusinessRuleException.class,
                () -> resolver.resolve("UNKNOWN")
        );
    }

    @Test
    @DisplayName("Linked strategies - Should apply balances correctly")
    void shouldApplyLinkedStrategiesCorrectly() {
        AccountDocument account = new AccountDocument();
        account.setBalance(100.0);

        assertEquals(LinkedAccountOperationType.DEBIT, linkedDebitStrategy.supports());
        StepVerifier.create(linkedDebitStrategy.apply(account, 50.0)).verifyComplete();
        assertEquals(50.0, account.getBalance());

        StepVerifier.create(linkedCreditStrategy.apply(account, 20.0)).verifyComplete();
        assertEquals(70.0, account.getBalance());

        StepVerifier.create(linkedReverseDebitStrategy.apply(account, 10.0)).verifyComplete();
        assertEquals(80.0, account.getBalance());

        StepVerifier.create(linkedDebitStrategy.apply(account, 100.0))
                .expectError(BusinessRuleException.class)
                .verify();
    }

    @Test
    @DisplayName("Linked strategy resolver - Should resolve existing strategy and return empty when missing")
    void shouldResolveLinkedDebitCardOperationStrategy() {
        LinkedDebitCardOperationStrategyResolver resolver =
                new LinkedDebitCardOperationStrategyResolver(List.of(linkedDebitStrategy, linkedCreditStrategy));

        assertTrue(resolver.resolve(LinkedAccountOperationType.DEBIT).isPresent());
        assertEquals(linkedDebitStrategy, resolver.resolve(LinkedAccountOperationType.DEBIT).orElseThrow());
        assertFalse(resolver.resolve(LinkedAccountOperationType.REVERSE_DEBIT).isPresent());
    }

    @Test
    @DisplayName("Number generators - Should generate valid account and debit card values")
    void shouldGenerateValidNumbers() {
        AccountNumberGeneratorImpl accountNumberGenerator = new AccountNumberGeneratorImpl();
        DebitCardNumberGenerator debitCardNumberGenerator = new DebitCardNumberGenerator();

        String accountNumber = accountNumberGenerator.generate();
        String cardNumber = debitCardNumberGenerator.generateCardNumber();
        String expiration = debitCardNumberGenerator.generateExpiration();

        assertTrue(accountNumber.matches("001-[A-Z0-9]{9}"));
        assertTrue(cardNumber.matches("4532-\\d{4}-\\d{4}-\\d{4}"));
        assertTrue(expiration.matches("\\d{2}/\\d{2}"));
    }
}
