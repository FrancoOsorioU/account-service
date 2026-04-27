package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.LinkDebitCardEvent;
import emeal.nttdata.accountservice.dto.LinkDebitCardResponseEvent;
import emeal.nttdata.accountservice.kafka.producer.YankiLinkDebitCardResponseProducer;
import emeal.nttdata.accountservice.service.YankiDebitCardValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class YankiLinkDebitCardRequestConsumer {
    private final ObjectMapper objectMapper;
    private final YankiDebitCardValidationService validationService;
    private final YankiLinkDebitCardResponseProducer responseProducer;

    @KafkaListener(
            topics = "${kafka.topics.yanki-link-debit-card-request}",
            groupId = "account-yanki-link-debit-card-group"
    )
    public void listen(String message) {
        try {
            LinkDebitCardEvent event = objectMapper.readValue(message, LinkDebitCardEvent.class);

            validationService.validateLinkDebitCard(event.getCorrelationId(), event)
                    .subscribe(
                            responseProducer::send,
                            error -> responseProducer.send(
                                    LinkDebitCardResponseEvent.builder()
                                            .correlationId(event.getCorrelationId())
                                            .success(Boolean.FALSE)
                                            .message("Error validating debit card")
                                            .debitCardNumber(event.getDebitCardNumber())
                                            .linkedAccountId(null)
                                            .build()
                            )
                    );
        } catch (Exception e) {
            throw new RuntimeException("Error processing Yanki link debit card request", e);
        }
    }
}
