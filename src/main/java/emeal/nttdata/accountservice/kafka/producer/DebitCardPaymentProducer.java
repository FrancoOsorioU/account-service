package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.DebitCardPaymentEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
@RequiredArgsConstructor
public class DebitCardPaymentProducer {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.debit-card-payment-response}")
    private String topicResponse;

    public Mono<Void> sendPaymentResponse(String correlationId,
                                          String accountId,
                                          Double amount,
                                          Boolean success,
                                          String errorMessage) {
        return Mono.fromCallable(() -> {
            DebitCardPaymentEvent event = DebitCardPaymentEvent.builder()
                    .correlationId(correlationId)
                    .accountId(accountId)
                    .amount(amount)
                    .success(success)
                    .errorMessage(errorMessage)
                    .build();

            String message = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topicResponse, correlationId, message);
            return message;
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

}
