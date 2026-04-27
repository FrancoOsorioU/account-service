package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.FindCustomerByIdEvent;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CustomerValidationPort;
import emeal.nttdata.accountservice.service.strategy.LinkedDebitCardOperationStrategyResolver;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LinkedDebitCardOperationService {

    private final AccountStorePort store;
    private final CustomerValidationPort customerValidationPort;
    private final LinkedDebitCardOperationStrategyResolver strategyResolver;

    public Single<LinkedDebitCardOperationResponseEvent> process(String correlationId,
                                                                 LinkedDebitCardOperationEvent event) {
        return RxJava3Adapter.monoToSingle(
                store.findByDebitCardNumber(event.getDebitCardNumber())
                        .flatMap(accountWithCard -> {
                            if (accountWithCard.getDebitCard() == null) {
                                return Mono.just(buildOperationErrorResponse(
                                        correlationId,
                                        event,
                                        "Account has no debit card associated"
                                ));
                            }

                            if (!GlobalConstants.STT_ACTIV.equals(accountWithCard.getDebitCard().getStatus())) {
                                return Mono.just(buildOperationErrorResponse(
                                        correlationId,
                                        event,
                                        "Debit card is not active"
                                ));
                            }

                            String customerCorrelationId = UUID.randomUUID().toString();

                            return RxJava3Adapter.singleToMono(
                                            customerValidationPort.validateCustomer(
                                                    customerCorrelationId,
                                                    FindCustomerByIdEvent.builder()
                                                            .correlationId(customerCorrelationId)
                                                            .customerId(accountWithCard.getCustomerId())
                                                            .build()
                                            )
                                    )
                                    .flatMap(customerResponse -> {
                                        if (!Boolean.TRUE.equals(customerResponse.getSuccess())) {
                                            return Mono.just(buildOperationErrorResponse(
                                                    correlationId,
                                                    event,
                                                    "Customer validation failed: " + customerResponse.getMessage()
                                            ));
                                        }

                                        if (!customerResponse.getDocumentNumber().equals(event.getDocumentNumber())) {
                                            return Mono.just(buildOperationErrorResponse(
                                                    correlationId,
                                                    event,
                                                    "Customer does not match account owner"
                                            ));
                                        }

                                        return executeOperation(accountWithCard, correlationId, event);
                                    });
                        })
                        .switchIfEmpty(Mono.just(
                                buildOperationErrorResponse(correlationId, event, "Debit card not found")
                        ))
        );
    }

    private Mono<LinkedDebitCardOperationResponseEvent> executeOperation(AccountDocument account,
                                                                         String correlationId,
                                                                         LinkedDebitCardOperationEvent event) {
        double amount = event.getAmount() != null ? event.getAmount() : 0.0;

        return strategyResolver.resolve(event.getOperationType())
                .map(strategy -> strategy.apply(account, amount)
                        .then(store.save(account))
                        .map(savedAccount -> LinkedDebitCardOperationResponseEvent.builder()
                                .correlationId(correlationId)
                                .success(Boolean.TRUE)
                                .message("Linked debit card operation processed successfully")
                                .debitCardNumber(event.getDebitCardNumber())
                                .linkedAccountId(savedAccount.getId())
                                .resultingBalance(savedAccount.getBalance())
                                .build())
                        .onErrorResume(BusinessRuleException.class, ex -> Mono.just(
                                buildOperationErrorResponse(correlationId, event, ex.getMessage())
                        )))
                .orElseGet(() -> Mono.just(
                        buildOperationErrorResponse(correlationId, event, "Unsupported operation type")
                ));
    }

    private LinkedDebitCardOperationResponseEvent buildOperationErrorResponse(
            String correlationId,
            LinkedDebitCardOperationEvent event,
            String message) {

        return LinkedDebitCardOperationResponseEvent.builder()
                .correlationId(correlationId)
                .success(Boolean.FALSE)
                .message(message)
                .debitCardNumber(event.getDebitCardNumber())
                .linkedAccountId(null)
                .resultingBalance(null)
                .build();
    }
}
