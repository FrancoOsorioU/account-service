package emeal.nttdata.accountservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import emeal.nttdata.accountservice.dto.AccountConfigCache;
import emeal.nttdata.accountservice.dto.FindAccountByIdEvent;
import emeal.nttdata.accountservice.dto.FindAccountResponseEvent;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.redis.AccountConfigReader;
import emeal.nttdata.accountservice.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class FindAccountConsumer {
    private final AccountRepository repository;
    private final AccountConfigReader accountConfigReader;
    private final AccountMapper mapper;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${kafka.topics.account-find-response}")
    private String findAccountResponseTopic;

    @KafkaListener(
            topics = "${kafka.topics.account-find-request}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void listen(String message) {
        try {
            FindAccountByIdEvent event =
                    objectMapper.readValue(message, FindAccountByIdEvent.class);

            repository.findById(event.getProductId())
                    .switchIfEmpty(Mono.error(
                            new RuntimeException("Account not found with id: " + event.getProductId())
                    ))
                    .flatMap(account -> {

                        AccountConfigCache cache = mapper.toAccountConfigCache(account);

                        return accountConfigReader.save(cache)
                                .thenReturn(account);
                    })
                    .subscribe(
                            account -> {
                                try {
                                    FindAccountResponseEvent response =
                                            mapper.toSuccessResponse(account, event.getCorrelationId());

                                    kafkaTemplate.send(
                                            findAccountResponseTopic,
                                            event.getCorrelationId(),
                                            objectMapper.writeValueAsString(response)
                                    );
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            },
                            error -> {
                                try {
                                    FindAccountResponseEvent response =
                                            mapper.toErrorResponse(
                                                    event.getCorrelationId(),
                                                    event.getProductId(),
                                                    error.getMessage()
                                            );

                                    kafkaTemplate.send(
                                            findAccountResponseTopic,
                                            event.getCorrelationId(),
                                            objectMapper.writeValueAsString(response)
                                    );
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                    );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
