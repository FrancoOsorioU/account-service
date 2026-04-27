package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.kafka.producer.CustomerValidationProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomerValidationResponseConsumer {

    private final CustomerValidationProducer customerValidationProducer;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${kafka.topics.customer-validation-response}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void listen(String message) {

        try {
            CustomerResponseEvent response =
                    objectMapper.readValue(message, CustomerResponseEvent.class);

            customerValidationProducer.completeResponse(response);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
