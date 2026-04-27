package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.ThirdPartyCreditPaymentResponse;
import emeal.nttdata.accountservice.dto.TransactionRequest;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.kafka.producer.SaveTransactionProducer;
import emeal.nttdata.accountservice.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class CreditPaymentResponseConsumer {

    private final ObjectMapper objectMapper;
    private final AccountRepository repository;
    private final SaveTransactionProducer saveTransactionProducer;

    @KafkaListener(
            topics = "${kafka.topics.third-party-payment-response}",
            groupId = "account-credit-payment-response-group"
    )
    public void onCreditPaymentResponse(String message) {
        Mono.fromCallable(() -> objectMapper.readValue(message, ThirdPartyCreditPaymentResponse.class))
                .flatMap(response -> {
                    if (Boolean.TRUE.equals(response.getSuccess())) {
                        return processCreditPaymentSuccess(response);
                    }
                    return Mono.empty();
                })
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe();
    }

    private Mono<Void> processCreditPaymentSuccess(ThirdPartyCreditPaymentResponse response) {
        return repository.findById(response.getAccountId())
                .switchIfEmpty(Mono.error(new BusinessRuleException("Cuenta no encontrada")))
                .flatMap(account -> {
                    account.setBalance(account.getBalance() - response.getAmount());
                    account.setCurrentMonthMovements(account.getCurrentMonthMovements() + 1);
                    return repository.save(account);
                })
                .flatMap(savedAccount -> {
                    TransactionRequest transferOut = TransactionRequest.builder()
                            .correlationId(response.getCorrelationId())
                            .customerId(savedAccount.getCustomerId())
                            .productId(savedAccount.getId())
                            .accountNumber(savedAccount.getAccountNumber())
                            .amount(response.getAmount())
                            .description("Transferencia saliente para pago de crédito tercero " + response.getCreditId())
                            .transactionType("TRANSFER_OUT")
                            .productType("ACCOUNT")
                            .targetAccountNumber(response.getCreditId())
                            .createdAt(Instant.now())
                            .build();

                    return saveTransactionProducer.send(transferOut);
                });
    }
}
