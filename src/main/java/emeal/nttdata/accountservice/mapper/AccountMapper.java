package emeal.nttdata.accountservice.mapper;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.document.DebitCardDocument;
import emeal.nttdata.accountservice.dto.AccountConfigCache;
import emeal.nttdata.accountservice.dto.FindAccountResponseEvent;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.model.TransferResponse;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Component
public class AccountMapper {

    public void addHolders(AccountRequest request, List<String> holders) {
        request.setHolders(holders);
    }

    public void addCustomerType(AccountRequest request, String customerType) {
        request.setCustomerType(AccountRequest.CustomerTypeEnum.fromValue(customerType));
    }

    public AccountDocument toDocument(AccountRequest request, String accountNumber) {
        return AccountDocument.builder()
                .customerId(request.getCustomerId())
                .accountType(request.getAccountType().getValue())
                .currency(request.getCurrency().toString())
                .balance(request.getBalance() != null ? request.getBalance() : 0.0)
                .maintenanceFee(request.getMaintenanceFee() != null ? request.getMaintenanceFee() : 0.0)
                .monthlyMovementLimit(request.getMonthlyMovementLimit())
                .allowedMovementDay(request.getAllowedMovementDay())
                .maxFreeTransactions(request.getMaxFreeTransactions() != null ? request.getMaxFreeTransactions() : 0)
                .transactionFee(request.getTransactionFee() != null ? request.getTransactionFee() : 0.0)
                .holders(request.getHolders() != null ? request.getHolders() : new ArrayList<>())
                .authorizedSigners(request.getAuthorizedSigners() != null ? request.getAuthorizedSigners() : new ArrayList<>())
                .customerId(request.getCustomerId())
                .accountNumber(accountNumber)
                .status(GlobalConstants.STT_ACTIV)
                .currentMonthMovements(0)
                .createdAt(Instant.now())
                .build();
    }

    public AccountResponse toResponse(AccountDocument document) {
        return new AccountResponse()
                .id(document.getId())
                .accountNumber(document.getAccountNumber())
                .customerId(document.getCustomerId())
                .accountType(AccountResponse.AccountTypeEnum.fromValue(document.getAccountType()))
                .currency(document.getCurrency())
                .balance(document.getBalance())
                .maintenanceFee(document.getMaintenanceFee())
                .monthlyMovementLimit(document.getMonthlyMovementLimit())
                .currentMonthMovements(document.getCurrentMonthMovements())
                .allowedMovementDay(document.getAllowedMovementDay())
                .maxFreeTransactions(document.getMaxFreeTransactions())
                .transactionFee(document.getTransactionFee())
                .holders(document.getHolders())
                .authorizedSigners(document.getAuthorizedSigners())
                .status(AccountResponse.StatusEnum.fromValue(document.getStatus()))
                .createdAt(document.getCreatedAt().atOffset(ZoneOffset.UTC));
    }

    public void updateDocument(AccountDocument existing, AccountRequest request) {
        if (request.getMaintenanceFee() != null) {
            existing.setMaintenanceFee(request.getMaintenanceFee());
        }

        if (request.getMonthlyMovementLimit() != null) {
            existing.setMonthlyMovementLimit(request.getMonthlyMovementLimit());
        }

        if (request.getAllowedMovementDay() != null) {
            existing.setAllowedMovementDay(request.getAllowedMovementDay());
        }

        if (request.getMaxFreeTransactions() != null) {
            existing.setMaxFreeTransactions(request.getMaxFreeTransactions());
        }

        if (request.getTransactionFee() != null) {
            existing.setTransactionFee(request.getTransactionFee());
        }

        if (request.getHolders() != null) {
            existing.setHolders(new ArrayList<>(request.getHolders()));
        }

        if (request.getAuthorizedSigners() != null) {
            existing.setAuthorizedSigners(new ArrayList<>(request.getAuthorizedSigners()));
        }
    }

    public DebitCardDocument toDebitCard(String customerId,
                                         String cardNumber,
                                         String expirationDate) {

        return DebitCardDocument.builder()
                .cardNumber(cardNumber)
                .cardHolder(customerId)
                .expirationDate(expirationDate)
                .status(GlobalConstants.STT_ACTIV)
                .createdAt(Instant.now())
                .build();
    }

    public void addDebitCard(AccountDocument account, DebitCardDocument debitCard) {
        account.setDebitCard(debitCard);
    }

    public AccountConfigCache toAccountConfigCache(AccountDocument account) {
        return AccountConfigCache.builder()
                .accountId(account.getId())
                .accountNumber(account.getAccountNumber())
                .maxFreeTransactions(account.getMaxFreeTransactions())
                .transactionFee(account.getTransactionFee())
                .allowedMovementDay(account.getAllowedMovementDay())
                .monthlyMovementLimit(account.getMonthlyMovementLimit())
                .currentMonthMovements(account.getCurrentMonthMovements())
                .status(account.getStatus())
                //.hasDebitCard(account.getDebitCard().get)
                .debitCardStatus(account.getDebitCard() == null ? "NOT EXIST" : account.getDebitCard().getStatus())
                .build();
    }

    public FindAccountResponseEvent toSuccessResponse(AccountDocument account, String correlationId) {
        return FindAccountResponseEvent.builder()
                .correlationId(correlationId)
                .success(Boolean.TRUE)
                .message("Account found successfully")
                .accountId(account.getId())
                .accountNumber(account.getAccountNumber())
                .maxFreeTransactions(account.getMaxFreeTransactions())
                .transactionFee(account.getTransactionFee())
                .allowedMovementDay(account.getAllowedMovementDay())
                .monthlyMovementLimit(account.getMonthlyMovementLimit())
                .currentMonthMovements(account.getCurrentMonthMovements())
                .status(account.getStatus())
                //.hasDebitCard(account.getHasDebitCard())
                .debitCardStatus(account.getDebitCard() != null ? account.getDebitCard().getStatus() : "NOT EXIST")
                .build();
    }

    public FindAccountResponseEvent toErrorResponse(String correlationId,
                                                    String productId,
                                                    String message) {
        return FindAccountResponseEvent.builder()
                .correlationId(correlationId)
                .success(Boolean.FALSE)
                .message(message != null ? message : "Account not found")
                .accountId(productId)
                .build();
    }

    public void applyThirdPartyTransfer(
            AccountDocument sourceAccount,
            AccountDocument targetAccount,
            double amount,
            double totalDebit
    ) {

        sourceAccount.setBalance(
                sourceAccount.getBalance() - totalDebit
        );

        targetAccount.setBalance(
                (targetAccount.getBalance() != null
                        ? targetAccount.getBalance()
                        : 0.0)
                        + amount
        );

        updateMonthlyMovements(sourceAccount);
        updateMonthlyMovements(targetAccount);
    }

    public TransferResponse toTransferResponse(
            String correlationId,
            AccountDocument source,
            AccountDocument target,
            double amount,
            double fee,
            double totalAmount,
            String description,
            String defaultDescription
    ) {

        TransferResponse response =
                new TransferResponse();

        response.setTransferId(correlationId);
        response.setFromAccountId(source.getId());
        response.setToAccountId(target.getId());
        response.setAmount(amount);
        response.setFee(fee);
        response.setTotalAmount(totalAmount);

        response.setDescription(
                resolveTransferDescription(
                        description,
                        defaultDescription
                )
        );

        response.setStatus(TransferResponse.StatusEnum.COMPLETED);
        response.setCreatedAt(OffsetDateTime.now());

        return response;
    }

    private void updateMonthlyMovements(
            AccountDocument account
    ) {
        if (account.getCurrentMonthMovements() == null) {
            account.setCurrentMonthMovements(1);
            return;
        }

        account.setCurrentMonthMovements(
                account.getCurrentMonthMovements() + 1
        );
    }

    private String resolveTransferDescription(
            String description,
            String defaultDescription
    ) {
        return description != null && !description.isBlank()
                ? description
                : defaultDescription;
    }
}
