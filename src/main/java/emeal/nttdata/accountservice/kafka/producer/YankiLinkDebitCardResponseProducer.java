package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.LinkDebitCardResponseEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class YankiLinkDebitCardResponseProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.yanki-link-debit-card-response}")
    private String responseTopic;

    public void send(LinkDebitCardResponseEvent event) {
        try {
            kafkaTemplate.send(responseTopic, event.getCorrelationId(), objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error serializing LinkDebitCardResponseEvent", e);
        }
    }
}
