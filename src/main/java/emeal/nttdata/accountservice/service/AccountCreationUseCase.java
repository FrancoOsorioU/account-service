package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.dto.CustomerCache;
import emeal.nttdata.accountservice.dto.CustomerResponseEvent;
import emeal.nttdata.accountservice.dto.FindCustomerByIdEvent;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.port.AccountCachePort;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.port.CustomerValidationPort;
import emeal.nttdata.accountservice.redis.CustomerConfigReader;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountCreationUseCase {

    private final AccountStorePort store;
    private final AccountCachePort cachePort;
    private final AccountMapper mapper;
    private final AccountValidationService validationService;
    private final AccountNumberGenerator numberGenerator;
    private final CustomerValidationPort customerValidationPort;
    private final CustomerConfigReader customerConfigReader;

    public Single<AccountResponse> create(AccountRequest request) {
        String correlationId = UUID.randomUUID().toString();

        FindCustomerByIdEvent customerEvent = FindCustomerByIdEvent.builder()
                .correlationId(correlationId)
                .customerId(request.getCustomerId())
                .build();

        return resolveCustomer(correlationId, customerEvent)
                .flatMap(customerResponse -> {
                    if (!Boolean.TRUE.equals(customerResponse.getSuccess())) {
                        return Single.error(new BusinessRuleException(customerResponse.getMessage()));
                    }

                    return RxJava3Adapter.monoToSingle(
                            Mono.just(customerResponse)
                                    .flatMap(r -> {
                                        mapper.addCustomerType(request, r.getCustomerType());
                                        mapper.addHolders(request, resolveHolders(request, r.getCustomerType()));

                                        return validationService.validate(request)
                                                .then(Mono.fromCallable(() ->
                                                        mapper.toDocument(request, numberGenerator.generate())
                                                ));
                                    })
                                    .flatMap(store::save)
                                    .flatMap(saved ->
                                            cachePort.save(saved)
                                                    .onErrorResume(ex -> Mono.empty())
                                                    .thenReturn(saved)
                                    )
                    );
                })
                .map(mapper::toResponse);
    }

    private Single<CustomerResponseEvent> resolveCustomer(
            String correlationId,
            FindCustomerByIdEvent customerEvent
    ) {
        Mono<CustomerResponseEvent> cacheMono = customerConfigReader.findById(customerEvent.getCustomerId())
                .map(cache -> CustomerResponseEvent.builder()
                        .correlationId(correlationId)
                        .success(cache.getSuccess())
                        .message(cache.getMessage())
                        .customerId(cache.getCustomerId())
                        .customerType(cache.getCustomerType())
                        .name(cache.getName())
                        .email(cache.getEmail())
                        .phone(cache.getPhone())
                        .documentNumber(cache.getDocumentNumber())
                        .build());

        Mono<CustomerResponseEvent> kafkaMono = Mono.defer(() ->
                RxJava3Adapter.singleToMono(
                                customerValidationPort.validateCustomer(correlationId, customerEvent)
                        )
                        .flatMap(response ->
                                customerConfigReader.save(CustomerCache.builder()
                                                .correlationId(response.getCorrelationId())
                                                .success(response.getSuccess())
                                                .message(response.getMessage())
                                                .customerId(response.getCustomerId())
                                                .customerType(response.getCustomerType())
                                                .name(response.getName())
                                                .email(response.getEmail())
                                                .phone(response.getPhone())
                                                .documentNumber(response.getDocumentNumber())
                                                .build())
                                        .thenReturn(response)
                        )
        );

        return RxJava3Adapter.monoToSingle(
                cacheMono.switchIfEmpty(kafkaMono)
        );
    }

    private List<String> resolveHolders(AccountRequest request, String customerType) {
        List<String> holders = request.getHolders() != null
                ? new ArrayList<>(request.getHolders())
                : new ArrayList<>();

        if ("BUSINESS".equals(customerType) && holders.isEmpty()) {
            holders.add(request.getCustomerId());
        }

        return holders;
    }
}
