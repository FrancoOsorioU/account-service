package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.kafka.producer.CreditDebtProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreditDebtResponseConsumer {
    private final CreditDebtProducer producer;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${kafka.topics.credit-debt-response}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(String message) {
        producer.completeRequest(message);
    }

}
