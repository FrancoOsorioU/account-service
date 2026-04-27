package emeal.nttdata.accountservice.adapter;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class MongoAccountStoreAdapter implements AccountStorePort {

    private final AccountRepository repository;

    @Override
    public Mono<AccountDocument> findById(String id) {
        return repository.findById(id);
    }

    @Override
    public Flux<AccountDocument> findAll() {
        return repository.findAll();
    }

    @Override
    public Flux<AccountDocument> findByCustomerId(String customerId) {
        return repository.findByCustomerId(customerId);
    }

    @Override
    public Mono<AccountDocument> save(AccountDocument account) {
        return repository.save(account);
    }

    @Override
    public Mono<Void> deleteById(String id) {
        return repository.deleteById(id);
    }

    @Override
    public Mono<Boolean> existsByCustomerIdAndAccountType(String customerId, String accountType) {
        return repository.existsByCustomerIdAndAccountType(customerId, accountType);
    }

    @Override
    public Mono<AccountDocument> findByAccountNumber(String accountNumber) {
        return repository.findByAccountNumber(accountNumber);
    }

    @Override
    public Mono<AccountDocument> findByDebitCardNumber(String cardNumber) {
        return repository.findByDebitCardCardNumber(cardNumber);
    }
}
