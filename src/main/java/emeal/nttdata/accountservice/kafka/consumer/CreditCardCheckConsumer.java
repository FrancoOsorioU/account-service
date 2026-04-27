package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.CreditCardCheckEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.publisher.MonoSink;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class CreditCardCheckConsumer {

    private final Map<String, MonoSink<Boolean>> pendingRequests = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${kafka.topics.credit-card-check-response}",
            groupId = "account-credit-card-check-group"
    )
    public void onResponse(String message) throws JsonProcessingException {
        CreditCardCheckEvent event = objectMapper.readValue(message, CreditCardCheckEvent.class);

        MonoSink<Boolean> sink = pendingRequests.remove(event.getCorrelationId());
        if (sink != null) {
            sink.success(event.getHasCard());
        }
    }

    public Mono<Boolean> waitForResponse(String correlationId) {
        return Mono.<Boolean>create(sink -> pendingRequests.put(correlationId, sink))
                .timeout(Duration.ofSeconds(5))
                .doFinally(signalType -> pendingRequests.remove(correlationId));
    }
}