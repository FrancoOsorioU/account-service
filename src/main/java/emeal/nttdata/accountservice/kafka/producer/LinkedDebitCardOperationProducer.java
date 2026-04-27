package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationResponseEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LinkedDebitCardOperationProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.linked-debit-card-operation-response}")
    private String responseTopic;

    public void send(LinkedDebitCardOperationResponseEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(responseTopic, event.getCorrelationId(), payload);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing LinkedDebitCardOperationResponseEvent", e);
        }
    }
}
