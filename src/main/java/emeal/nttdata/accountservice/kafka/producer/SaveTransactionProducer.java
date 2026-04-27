package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.TransactionRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class SaveTransactionProducer {
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.account-transaction-deposit-request}")
    private String topic;

    public Mono<Void> send(TransactionRequest event) {
        System.out.println("Sending AccountDepositEvent to Kafka: " + event);
        return Mono.fromRunnable(() -> {
            try {
                kafkaTemplate.send(topic, event.getCorrelationId(), objectMapper.writeValueAsString(event));
            } catch (JsonProcessingException e) {
                throw new RuntimeException("Error serializing AccountDepositEvent", e);
            }
        });
    }
}
