package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.DebtCheckEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
@RequiredArgsConstructor
public class DebtCheckProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.debt-check-request}")
    private String topicRequest;

    public Mono<Void> sendDebtCheckRequest(String correlationId, String customerId) {
        return Mono.fromRunnable(() -> {
                    try {
                        DebtCheckEvent event = new DebtCheckEvent(correlationId, customerId, null);
                        String message = objectMapper.writeValueAsString(event);
                        kafkaTemplate.send(topicRequest, correlationId, message);
                    } catch (JsonProcessingException e) {
                        throw new RuntimeException("Error serializing DebtCheckEvent", e);
                    }
                })
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }
}
