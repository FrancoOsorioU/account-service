package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.TransferEvent;
import emeal.nttdata.accountservice.repository.AccountRepository;
import emeal.nttdata.accountservice.service.AccountConfigCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class KafkaTransferConsumer {

    private final AccountRepository accountRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final AccountConfigCacheService cacheService;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.transfer-response}")
    private String topicResponse;

    @KafkaListener(
            topics = "${kafka.topics.transfer-request}",
            groupId = "account-transfer-group"
    )
    public void onTransferRequest(String message) throws JsonProcessingException {
        TransferEvent event = objectMapper.readValue(message, TransferEvent.class);

        executeTransfer(event)
                .subscribe(
                        this::sendResponse,
                        error -> sendResponse(new TransferEvent(
                                event.getCorrelationId(),
                                event.getSourceAccountNumber(),
                                event.getTargetAccountNumber(),
                                event.getAmount(),
                                false,
                                error.getMessage()
                        ))
                );
    }

    private Mono<TransferEvent> executeTransfer(TransferEvent event) {
        return accountRepository.findByAccountNumber(event.getSourceAccountNumber())
                .switchIfEmpty(Mono.error(new RuntimeException("Cuenta origen no encontrada")))
                .flatMap(source -> {
                    if (source.getBalance() < event.getAmount()) {
                        return Mono.error(new RuntimeException("Saldo insuficiente"));
                    }
                    source.setBalance(source.getBalance() - event.getAmount());
                    return accountRepository.save(source)
                            .flatMap(savedSource -> cacheService.save(savedSource).thenReturn(savedSource));
                })
                .flatMap(savedSource ->
                        accountRepository.findByAccountNumber(event.getTargetAccountNumber())
                                .switchIfEmpty(Mono.error(new RuntimeException("Cuenta destino no encontrada")))
                                .flatMap(target -> {
                                    target.setBalance(target.getBalance() + event.getAmount());
                                    return accountRepository.save(target)
                                            .flatMap(savedTarget -> cacheService.save(savedTarget).thenReturn(savedTarget));
                                })
                )
                .map(saved -> new TransferEvent(
                        event.getCorrelationId(),
                        event.getSourceAccountNumber(),
                        event.getTargetAccountNumber(),
                        event.getAmount(),
                        true,
                        null
                ));
    }

    private void sendResponse(TransferEvent response) {
        try {
            String message = objectMapper.writeValueAsString(response);
            kafkaTemplate.send(topicResponse, response.getCorrelationId(), message);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing transfer response", e);
        }
    }
}
