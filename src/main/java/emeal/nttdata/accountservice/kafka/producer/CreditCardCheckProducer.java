package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.CreditCardCheckEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class CreditCardCheckProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.credit-card-check-request}")
    public String TOPIC_REQUEST;

    public Mono<Void> sendCheckRequest(String correlationId, String customerId) {
        return Mono.fromCallable(() -> {
            CreditCardCheckEvent event = new CreditCardCheckEvent(correlationId, customerId, null);
            String message = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC_REQUEST, correlationId, message);
            return message;
        }).then();
    }
}
