package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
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
import emeal.nttdata.accountservice.service.support.AccountMovementTracker;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountMovementService {

    private final AccountStorePort store;
    private final AccountMapper mapper;
    private final TransactionPublisherPort transactionPublisher;
    private final CreditPaymentPort creditPaymentPort;
    private final AccountTypeRuleResolver accountTypeRuleResolver;
    private final AccountMovementTracker movementTracker;

    public Single<AccountResponse> payThirdPartyCredit(String accountId,
                                                       ThirdPartyCreditPaymentRequest request,
                                                       String correlationId) {
        return RxJava3Adapter.monoToSingle(
                store.findById(accountId)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(accountId)))
                        .flatMap(account -> {
                            if (account.getBalance() < request.getAmount()) {
                                return Mono.error(new BusinessRuleException("Saldo insuficiente"));
                            }

                            ThirdPartyCreditPaymentEvent creditRequest = ThirdPartyCreditPaymentEvent.builder()
                                    .correlationId(correlationId)
                                    .customerId(account.getCustomerId())
                                    .accountId(accountId)
                                    .creditId(request.getCreditId())
                                    .amount(request.getAmount())
                                    .description(request.getDescription())
                                    .createdAt(Instant.now())
                                    .build();

                            return creditPaymentPort.requestPayment(creditRequest)
                                    .then(Mono.just(mapper.toResponse(account)));
                        })
        );
    }

    public Single<AccountResponse> payWithDebitCard(String accountId, DebitCardPaymentRequest request) {
        return RxJava3Adapter.monoToSingle(
                store.findById(accountId)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(accountId)))
                        .flatMap(account -> validateDebitCardPayment(account, request)
                                .then(applyDebitCardPayment(account, request)))
                        .flatMap(store::save)
                        .flatMap(savedAccount -> publishDebitCardPaymentTransaction(savedAccount, request)
                                .thenReturn(savedAccount))
                        .map(mapper::toResponse)
        );
    }

    public Single<AccountResponse> withdrawFromAccount(String id, AccountMovementRequest request) {
        return RxJava3Adapter.monoToSingle(
                store.findById(id)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(id)))
                        .flatMap(account -> {
                            validateWithdrawRequest(account, request);

                            double amount = request.getAmount();
                            int currentMovements = movementTracker.resolveCurrentMonthMovements(account);
                            double fee = accountTypeRuleResolver.resolve(account.getAccountType())
                                    .calculateWithdrawFee(account, currentMovements);
                            double totalDebit = amount + fee;

                            accountTypeRuleResolver.resolve(account.getAccountType())
                                    .validateWithdraw(account, currentMovements);

                            if (account.getBalance() < totalDebit) {
                                return Mono.error(new BusinessRuleException("Insufficient balance"));
                            }

                            account.setBalance(account.getBalance() - totalDebit);
                            movementTracker.registerMovement(account);

                            return store.save(account)
                                    .flatMap(savedAccount -> {
                                        TransactionRequest txEvent = TransactionRequest.builder()
                                                .correlationId(UUID.randomUUID().toString())
                                                .customerId(savedAccount.getCustomerId())
                                                .productId(savedAccount.getId())
                                                .accountNumber(savedAccount.getAccountNumber())
                                                .amount(totalDebit)
                                                .description("Withdrawal from account")
                                                .transactionType(GlobalConstants.WITHDRAWAL)
                                                .productType(GlobalConstants.ACCOUNT)
                                                .createdAt(Instant.now())
                                                .build();

                                        return transactionPublisher.publish(txEvent)
                                                .thenReturn(savedAccount);
                                    })
                                    .map(mapper::toResponse);
                        })
        );
    }

    public Single<AccountResponse> depositToAccount(String id, AccountMovementRequest request) {
        return RxJava3Adapter.monoToSingle(
                store.findById(id)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(id)))
                        .flatMap(account -> validateDeposit(account, request).thenReturn(account))
                        .map(account -> {
                            double currentBalance = account.getBalance() != null ? account.getBalance() : 0.0;
                            account.setBalance(currentBalance + request.getAmount());

                            this.movementTracker.registerMovement(account);

                            return account;
                        })
                        .flatMap(store::save)
                        .flatMap(savedAccount -> sendTransactionDeposit(savedAccount, request).thenReturn(savedAccount))
                        .map(mapper::toResponse)
        );
    }

    private Mono<Void> validateDebitCardPayment(AccountDocument account, DebitCardPaymentRequest request) {
        if (request.getAmount() == null || request.getAmount() <= 0) {
            return Mono.error(new BusinessRuleException("El monto del pago debe ser mayor a 0"));
        }

        if (account.getDebitCard() == null) {
            return Mono.error(new BusinessRuleException("La cuenta no tiene una tarjeta de dÃ©bito asociada"));
        }

        if (!GlobalConstants.STT_ACTIV.equalsIgnoreCase(account.getStatus())) {
            return Mono.error(new BusinessRuleException("La cuenta no estÃ¡ activa"));
        }

        if (account.getDebitCard().getStatus() == null ||
                !GlobalConstants.STT_ACTIV.equalsIgnoreCase(account.getDebitCard().getStatus())) {
            return Mono.error(new BusinessRuleException("La tarjeta de dÃ©bito no estÃ¡ activa"));
        }

        if (request.getCardNumber() != null &&
                !request.getCardNumber().equals(account.getDebitCard().getCardNumber())) {
            return Mono.error(new BusinessRuleException("La tarjeta no corresponde a la cuenta indicada"));
        }

        if (account.getBalance() == null || account.getBalance() < request.getAmount()) {
            return Mono.error(new BusinessRuleException("Saldo insuficiente para realizar el pago con tarjeta de dÃ©bito"));
        }

        return Mono.empty();
    }

    private Mono<AccountDocument> applyDebitCardPayment(AccountDocument account, DebitCardPaymentRequest request) {
        account.setBalance(account.getBalance() - request.getAmount());
        account.setMovementMonth(account.getMovementMonth() != null ? account.getMovementMonth() + 1 : 1);
        return Mono.just(account);
    }

    private Mono<Void> publishDebitCardPaymentTransaction(AccountDocument account, DebitCardPaymentRequest request) {
        TransactionRequest transaction = TransactionRequest.builder()
                .correlationId(UUID.randomUUID().toString())
                .customerId(account.getCustomerId())
                .productId(account.getId())
                .productType(GlobalConstants.DEBIT_CARD)
                .transactionType(GlobalConstants.DEBIT_CARD_PAYMENT)
                .accountNumber(account.getAccountNumber())
                .amount(request.getAmount())
                .description(request.getDescription() != null
                        ? request.getDescription()
                        : GlobalConstants.MSJ_PAY_CREDIT_CARD)
                .build();

        return transactionPublisher.publish(transaction);
    }

    private Mono<Void> sendTransactionDeposit(AccountDocument account, AccountMovementRequest request) {
        TransactionRequest event = TransactionRequest.builder()
                .correlationId(UUID.randomUUID().toString())
                .customerId(account.getCustomerId())
                .productId(account.getId())
                .accountNumber(account.getAccountNumber())
                .amount(request.getAmount())
                .description(request.getDescription() != null ? request.getDescription() : GlobalConstants.MSJ_DEPOSIT)
                .transactionType(GlobalConstants.DEPOSIT)
                .productType(GlobalConstants.ACCOUNT)
                .createdAt(Instant.now())
                .build();

        return transactionPublisher.publish(event);
    }

    private void validateWithdrawRequest(AccountDocument account, AccountMovementRequest request) {
        if (!GlobalConstants.STT_ACTIV.equals(account.getStatus())) {
            throw new BusinessRuleException("Account is not active");
        }

        if (request == null || request.getAmount() == null || request.getAmount() <= 0) {
            throw new BusinessRuleException("Amount must be greater than zero");
        }

        if (account.getAccountType() == null) {
            throw new BusinessRuleException("Account type is invalid");
        }
    }

    private Mono<Void> validateDeposit(AccountDocument account, AccountMovementRequest request) {
        if (request == null || request.getAmount() == null) {
            return Mono.error(new BusinessRuleException("Amount is required"));
        }

        if (request.getAmount() <= 0) {
            return Mono.error(new BusinessRuleException("Amount must be greater than zero"));
        }

        if (GlobalConstants.STT_CANCEL.equals(account.getStatus())) {
            return Mono.error(new BusinessRuleException("Account is inactive"));
        }

        if (AccountResponse.AccountTypeEnum.FIXED_TERM.name().equals(account.getAccountType())) {
            return validateFixedTermDepositRules(account);
        }

        return Mono.empty();
    }

    private Mono<Void> validateFixedTermDepositRules(AccountDocument account) {
        LocalDate today = LocalDate.now();
        Integer allowedDay = account.getAllowedMovementDay();

        if (allowedDay == null) {
            return Mono.error(new BusinessRuleException(
                    "Allowed movement day is not configured for fixed term account"));
        }

        if (today.getDayOfMonth() != allowedDay) {
            return Mono.error(new BusinessRuleException(
                    "Fixed term account only allows transactions on day " + allowedDay + " of the month"));
        }

        int currentMonthMovements = account.getCurrentMonthMovements() == null ? 0 : account.getCurrentMonthMovements();
        if (currentMonthMovements >= 1) {
            return Mono.error(new BusinessRuleException(
                    "Fixed term account only allows one movement in the configured day of the month"));
        }

        return Mono.empty();
    }
}
