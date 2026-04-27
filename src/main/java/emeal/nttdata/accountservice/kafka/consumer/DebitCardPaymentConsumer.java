package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.DebitCardPaymentEvent;
import emeal.nttdata.accountservice.kafka.producer.DebitCardPaymentProducer;
import emeal.nttdata.accountservice.service.DebitCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import reactor.adapter.rxjava.RxJava3Adapter;

@Component
@RequiredArgsConstructor
public class DebitCardPaymentConsumer {
    private final ObjectMapper objectMapper;
    private final DebitCardService service;
    private final DebitCardPaymentProducer producer;

    @KafkaListener(
            topics = "${kafka.topics.debit-card-payment-request}",
            groupId = "account-group"
    )
    public void onPaymentRequest(String message) throws JsonProcessingException {
        DebitCardPaymentEvent event = objectMapper.readValue(message, DebitCardPaymentEvent.class);

        RxJava3Adapter.singleToMono(
                        service.paymentProcess(event.getAccountId(), event.getAmount())
                )
                .flatMap(saved -> producer.sendPaymentResponse(
                        event.getCorrelationId(),
                        event.getAccountId(),
                        event.getAmount(),
                        true,
                        null
                ))
                .onErrorResume(ex -> {
                    return producer.sendPaymentResponse(
                            event.getCorrelationId(),
                            event.getAccountId(),
                            event.getAmount(),
                            false,
                            ex.getMessage()
                    );
                })
                .subscribe();
    }
}