package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.DebtCheckEvent;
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
public class DebtCheckConsumer {
    private final Map<String, MonoSink<Boolean>> pendingRequests = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${kafka.topics.debt-check-response}",
            groupId = "account-debt-check-group"
    )
    public void onDebtCheckResponse(String message) throws JsonProcessingException {
        DebtCheckEvent event = objectMapper.readValue(message, DebtCheckEvent.class);

        MonoSink<Boolean> sink = pendingRequests.remove(event.getCorrelationId());
        if (sink != null) {
            sink.success(event.getHasOverdueDebt());
        }
    }

    public Mono<Boolean> waitForResponse(String correlationId) {
        return Mono.<Boolean>create(sink -> pendingRequests.put(correlationId, sink))
                .timeout(Duration.ofSeconds(5))
                .doFinally(signalType -> pendingRequests.remove(correlationId));
    }
}
