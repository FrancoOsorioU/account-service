package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.ThirdPartyCreditPaymentEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class CreditPaymentProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.third-party-payment-request}")
    private String paymentRequestTopic;

    public Mono<Void> sendCreditPaymentRequest(ThirdPartyCreditPaymentEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);

            return Mono.fromFuture(
                    kafkaTemplate.send(paymentRequestTopic, event.getCorrelationId(), payload)
            ).then();

        } catch (JsonProcessingException e) {
            return Mono.error(new RuntimeException("Error serializando ThirdPartyCreditPaymentRequest", e));
        }
    }
}
