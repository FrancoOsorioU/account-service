package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.exception.AccountNotFoundException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.port.AccountCachePort;
import emeal.nttdata.accountservice.port.AccountStorePort;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AccountCrudService {

    private final AccountStorePort store;
    private final AccountCachePort cachePort;
    private final AccountMapper mapper;
    private final AccountUpdateValidator updateValidator;

    public Single<AccountResponse> findById(String id) {
        return RxJava3Adapter.monoToSingle(
                store.findById(id)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(id)))
        ).map(mapper::toResponse);
    }

    public Observable<AccountResponse> findAll() {
        return RxJava3Adapter.fluxToObservable(store.findAll())
                .map(mapper::toResponse);
    }

    public Observable<AccountResponse> findByCustomerId(String customerId) {
        return RxJava3Adapter.fluxToObservable(store.findByCustomerId(customerId))
                .map(mapper::toResponse);
    }

    public Single<AccountResponse> update(String id, AccountRequest request) {
        return RxJava3Adapter.monoToSingle(
                store.findById(id)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(id)))
                        .flatMap(existing -> {
                            updateValidator.validate(existing, request);
                            mapper.updateDocument(existing, request);
                            return store.save(existing);
                        })
                        .flatMap(saved -> cachePort.save(saved).thenReturn(saved))
        ).map(mapper::toResponse);
    }

    public Completable delete(String id) {
        return RxJava3Adapter.monoToCompletable(
                store.findById(id)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(id)))
                        .flatMap(doc -> store.deleteById(doc.getId()))
        );
    }
}
