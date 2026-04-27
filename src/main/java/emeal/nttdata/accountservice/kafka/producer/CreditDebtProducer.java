package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.CheckCustomerDebtEvent;
import emeal.nttdata.accountservice.dto.CreditDebtResponse;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.subjects.SingleSubject;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class CreditDebtProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.credit-debt-request}")
    private String topicRequest;

    private final Map<String, SingleSubject<CreditDebtResponse>> pendingRequests =
            new ConcurrentHashMap<>();

    public Single<CreditDebtResponse> requestDebtValidation(String correlationId, CheckCustomerDebtEvent event) {
        SingleSubject<CreditDebtResponse> promise = SingleSubject.create();
        pendingRequests.put(correlationId, promise);

        return Single.fromCallable(() -> objectMapper.writeValueAsString(event))
                .doOnSuccess(payload -> kafkaTemplate.send(topicRequest, correlationId, payload))
                .flatMap(ignore -> promise.timeout(10, TimeUnit.SECONDS))
                .doFinally(() -> pendingRequests.remove(correlationId));
    }

    public void completeRequest(String message) {
        Mono.fromCallable(() -> objectMapper.readValue(message, CreditDebtResponse.class))
                .doOnNext(response -> {
                    SingleSubject<CreditDebtResponse> promise =
                            pendingRequests.remove(response.getCorrelationId());

                    if (promise != null && !promise.hasValue()) {
                        promise.onSuccess(response);
                    }
                })
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe();
    }
}
