package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.dto.FindCustomerByIdEvent;
import emeal.nttdata.accountservice.dto.LinkDebitCardEvent;
import emeal.nttdata.accountservice.dto.LinkDebitCardResponseEvent;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CustomerValidationPort;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static emeal.nttdata.accountservice.utils.GlobalConstants.STT_ACTIV;

@Service
@RequiredArgsConstructor
public class YankiDebitCardValidationServiceImpl implements YankiDebitCardValidationService {

    private final AccountStorePort accountStore;
    private final CustomerValidationPort customerValidationPort;

    @Override
    public Single<LinkDebitCardResponseEvent> validateLinkDebitCard(String correlationId, LinkDebitCardEvent event) {
        return RxJava3Adapter.monoToSingle(
                accountStore.findByDebitCardNumber(event.getDebitCardNumber())
                        .flatMap(accountWithCard -> {
                            if (accountWithCard.getDebitCard() == null) {
                                return Mono.just(
                                        buildErrorResponse(
                                                correlationId,
                                                event.getDebitCardNumber(),
                                                "Account has no debit card associated"
                                        )
                                );
                            }

                            if (Boolean.TRUE.equals(event.getFlagPay())) {
                                if (accountWithCard.getBalance() == null ||
                                        accountWithCard.getBalance().compareTo(event.getAmount()) < 0) {
                                    return Mono.just(
                                            buildErrorResponse(
                                                    correlationId,
                                                    event.getDebitCardNumber(),
                                                    "Insufficient balance for payment"
                                            )
                                    );
                                }
                            }

                            if (!STT_ACTIV.equals(accountWithCard.getDebitCard().getStatus())) {
                                return Mono.just(
                                        buildErrorResponse(
                                                correlationId,
                                                event.getDebitCardNumber(),
                                                "Debit card is not active"
                                        )
                                );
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
                                            return Mono.just(
                                                    buildErrorResponse(
                                                            correlationId,
                                                            event.getDebitCardNumber(),
                                                            "Customer validation failed: " + customerResponse.getMessage()
                                                    )
                                            );
                                        }

                                        if (!customerResponse.getDocumentNumber().equals(event.getDocumentNumber())) {
                                            return Mono.just(
                                                    buildErrorResponse(
                                                            correlationId,
                                                            event.getDebitCardNumber(),
                                                            "Customer does not match account owner"
                                                    )
                                            );
                                        }

                                        return Mono.just(
                                                LinkDebitCardResponseEvent.builder()
                                                        .correlationId(correlationId)
                                                        .success(Boolean.TRUE)
                                                        .message("Debit card validated successfully")
                                                        .debitCardNumber(event.getDebitCardNumber())
                                                        .linkedAccountId(accountWithCard.getId())
                                                        .build()
                                        );
                                    });
                        })
                        .switchIfEmpty(Mono.just(
                                buildErrorResponse(
                                        correlationId,
                                        event.getDebitCardNumber(),
                                        "Debit card not found"
                                )
                        ))
        );
    }

    private LinkDebitCardResponseEvent buildErrorResponse(String correlationId,
                                                          String debitCardNumber,
                                                          String message) {
        return LinkDebitCardResponseEvent.builder()
                .correlationId(correlationId)
                .success(Boolean.FALSE)
                .message(message)
                .debitCardNumber(debitCardNumber)
                .linkedAccountId(null)
                .build();
    }
}
