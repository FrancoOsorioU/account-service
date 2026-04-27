package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationEvent;
import emeal.nttdata.accountservice.dto.LinkedDebitCardOperationResponseEvent;
import emeal.nttdata.accountservice.kafka.producer.LinkedDebitCardOperationProducer;
import emeal.nttdata.accountservice.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LinkedDebitCardOperationConsumer {

    private final ObjectMapper objectMapper;
    private final AccountService accountService;
    private final LinkedDebitCardOperationProducer producer;

    @KafkaListener(
            topics = "${kafka.topics.linked-debit-card-operation-request}",
            groupId = "account-linked-debit-card-operation-group"
    )
    public void listen(String message) {
        try {
            LinkedDebitCardOperationEvent event =
                    objectMapper.readValue(message, LinkedDebitCardOperationEvent.class);

            LinkedDebitCardOperationResponseEvent response =
                    accountService.processLinkedDebitCardOperation(
                            event.getCorrelationId(),
                            event
                    ).blockingGet();

            producer.send(response);

        } catch (Exception e) {
            throw new RuntimeException("Error processing LinkedDebitCardOperationEvent", e);
        }
    }
}
