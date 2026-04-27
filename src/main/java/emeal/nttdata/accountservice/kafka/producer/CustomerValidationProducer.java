package emeal.nttdata.accountservice.kafka.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.dto.FindCustomerByIdEvent;
import emeal.nttdata.accountservice.exception.ServiceUnavailableException;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.subjects.SingleSubject;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class CustomerValidationProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final Map<String, SingleSubject<CustomerResponseEvent>> pendingRequests = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.customer-validation-request}")
    private String customerValidationRequestTopic;

    public Single<CustomerResponseEvent> requestCustomerValidation(String correlationId,
                                                                   FindCustomerByIdEvent event) {

        SingleSubject<CustomerResponseEvent> subject = SingleSubject.create();
        pendingRequests.put(correlationId, subject);

        try {
            String payload = objectMapper.writeValueAsString(event);

            kafkaTemplate.send(customerValidationRequestTopic, event.getCustomerId(), payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            SingleSubject<CustomerResponseEvent> removed = pendingRequests.remove(correlationId);
                            if (removed != null) {
                                removed.onError(new ServiceUnavailableException("customer-service"));
                            }
                        }
                    });

        } catch (Exception e) {
            pendingRequests.remove(correlationId);
            subject.onError(e);
        }

        return subject
                .timeout(10, TimeUnit.SECONDS)
                .doOnError(error -> pendingRequests.remove(correlationId));
    }

    public void completeResponse(CustomerResponseEvent response) {
        SingleSubject<CustomerResponseEvent> subject =
                pendingRequests.remove(response.getCorrelationId());

        if (subject != null && !subject.hasThrowable() && !subject.hasValue()) {
            subject.onSuccess(response);
        }
    }
}