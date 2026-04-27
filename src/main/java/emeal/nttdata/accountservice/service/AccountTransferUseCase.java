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
import emeal.nttdata.accountservice.service.support.AccountMovementTracker;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;

@Service
@RequiredArgsConstructor
public class AccountTransferUseCase {

    private final AccountStorePort store;
    private final AccountMapper mapper;
    private final TransactionPublisherPort transactionPublisher;
    private final AccountTypeRuleResolver accountTypeRuleResolver;
    private final AccountMovementTracker movementTracker;

    public Single<TransferResponse> transferBetweenOwnAccounts(SameCustomerTransferRequest request) {
        return executeTransfer(
                request.getFromAccountId(),
                request.getToAccountId(),
                request.getAmount(),
                request.getDescription(),
                this::validateSameCustomerTransfer,
                "Own account transfer"
        );
    }

    public Single<TransferResponse> transferToThirdParty(ThirdPartyTransferRequest request) {
        return executeTransfer(
                request.getFromAccountId(),
                request.getToAccountId(),
                request.getAmount(),
                request.getDescription(),
                this::validateThirdPartyTransfer,
                "Third party transfer"
        );
    }

    private Single<TransferResponse> executeTransfer(
            String fromAccountId,
            String toAccountId,
            Double amount,
            String description,
            BiConsumer<AccountDocument, AccountDocument> specificValidation,
            String defaultDescription
    ) {
        return RxJava3Adapter.monoToSingle(
                Mono.zip(
                                store.findById(fromAccountId)
                                        .switchIfEmpty(Mono.error(new AccountNotFoundException(fromAccountId))),
                                store.findById(toAccountId)
                                        .switchIfEmpty(Mono.error(new AccountNotFoundException(toAccountId)))
                        )
                        .flatMap(tuple -> {
                            AccountDocument sourceAccount = tuple.getT1();
                            AccountDocument targetAccount = tuple.getT2();

                            validateTransferRequest(fromAccountId, toAccountId, amount);
                            validateBaseTransferRules(sourceAccount, targetAccount, amount);
                            specificValidation.accept(sourceAccount, targetAccount);

                            int sourceCurrentMovements = movementTracker.resolveCurrentMonthMovements(sourceAccount);
                            int targetCurrentMovements = movementTracker.resolveCurrentMonthMovements(targetAccount);

                            accountTypeRuleResolver.resolve(sourceAccount.getAccountType())
                                    .validateWithdraw(sourceAccount, sourceCurrentMovements);
                            accountTypeRuleResolver.resolve(targetAccount.getAccountType())
                                    .validateTransferDeposit(targetAccount, targetCurrentMovements);

                            double fee = accountTypeRuleResolver.resolve(sourceAccount.getAccountType())
                                    .calculateWithdrawFee(sourceAccount, sourceCurrentMovements);
                            double totalDebit = amount + fee;

                            if (sourceAccount.getBalance() < totalDebit) {
                                return Mono.error(new BusinessRuleException("Insufficient balance"));
                            }

                            mapper.applyThirdPartyTransfer(sourceAccount, targetAccount, amount, totalDebit);

                            String correlationId = UUID.randomUUID().toString();

                            return store.save(sourceAccount)
                                    .flatMap(savedSource ->
                                            store.save(targetAccount)
                                                    .flatMap(savedTarget ->
                                                            sendTransferTransactions(
                                                                    correlationId,
                                                                    savedSource,
                                                                    savedTarget,
                                                                    amount,
                                                                    fee,
                                                                    description
                                                            ).thenReturn(
                                                                    mapper.toTransferResponse(
                                                                            correlationId,
                                                                            savedSource,
                                                                            savedTarget,
                                                                            amount,
                                                                            fee,
                                                                            totalDebit,
                                                                            description,
                                                                            defaultDescription
                                                                    )
                                                            )
                                                    )
                                    );
                        })
        );
    }

    private void validateTransferRequest(String fromAccountId, String toAccountId, Double amount) {
        if (fromAccountId == null || fromAccountId.isBlank()) {
            throw new BusinessRuleException("Source account id is required");
        }

        if (toAccountId == null || toAccountId.isBlank()) {
            throw new BusinessRuleException("Target account id is required");
        }

        if (amount == null || amount <= 0) {
            throw new BusinessRuleException("Amount must be greater than zero");
        }
    }

    private void validateBaseTransferRules(AccountDocument sourceAccount,
                                           AccountDocument targetAccount,
                                           Double amount) {
        if (sourceAccount.getId().equals(targetAccount.getId())) {
            throw new BusinessRuleException("Source and target accounts must be different");
        }

        if (!GlobalConstants.STT_ACTIV.equals(sourceAccount.getStatus())) {
            throw new BusinessRuleException("Source account is not active");
        }

        if (!GlobalConstants.STT_ACTIV.equals(targetAccount.getStatus())) {
            throw new BusinessRuleException("Target account is not active");
        }

        if (amount == null || amount <= 0) {
            throw new BusinessRuleException("Amount must be greater than zero");
        }

        if (sourceAccount.getAccountType() == null) {
            throw new BusinessRuleException("Source account type is invalid");
        }

        if (targetAccount.getAccountType() == null) {
            throw new BusinessRuleException("Target account type is invalid");
        }
    }

    private void validateSameCustomerTransfer(AccountDocument sourceAccount, AccountDocument targetAccount) {
        if (!Objects.equals(sourceAccount.getCustomerId(), targetAccount.getCustomerId())) {
            throw new BusinessRuleException("Accounts must belong to the same customer");
        }
    }

    private void validateThirdPartyTransfer(AccountDocument sourceAccount, AccountDocument targetAccount) {
        if (Objects.equals(sourceAccount.getCustomerId(), targetAccount.getCustomerId())) {
            throw new BusinessRuleException("Target account must belong to a different customer");
        }
    }

    private Mono<Void> sendTransferTransactions(
            String correlationId,
            AccountDocument sourceAccount,
            AccountDocument targetAccount,
            Double amount,
            Double fee,
            String description
    ) {
        TransactionRequest debitEvent = TransactionRequest.builder()
                .correlationId(correlationId)
                .customerId(sourceAccount.getCustomerId())
                .productId(sourceAccount.getId())
                .accountNumber(sourceAccount.getAccountNumber())
                .targetAccountNumber(targetAccount.getAccountNumber())
                .amount(amount + fee)
                .description("Transferencia enviada a " + targetAccount.getAccountNumber())
                .transactionType("TRANSFER_OUT")
                .productType("ACCOUNT")
                .createdAt(Instant.now())
                .build();

        TransactionRequest creditEvent = TransactionRequest.builder()
                .correlationId(correlationId)
                .customerId(targetAccount.getCustomerId())
                .productId(targetAccount.getId())
                .accountNumber(targetAccount.getAccountNumber())
                .targetAccountNumber(sourceAccount.getAccountNumber())
                .amount(amount)
                .description("Transferencia recibida de " + sourceAccount.getAccountNumber())
                .transactionType("TRANSFER_IN")
                .productType("ACCOUNT")
                .createdAt(Instant.now())
                .build();

        return transactionPublisher.publish(debitEvent)
                .then(transactionPublisher.publish(creditEvent));
    }
}
