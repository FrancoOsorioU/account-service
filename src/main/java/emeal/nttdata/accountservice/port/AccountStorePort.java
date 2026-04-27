package emeal.nttdata.accountservice.port;

import emeal.nttdata.accountservice.document.AccountDocument;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface AccountStorePort {
    Mono<AccountDocument> findById(String id);
    Flux<AccountDocument> findAll();
    Flux<AccountDocument> findByCustomerId(String customerId);
    Mono<AccountDocument> save(AccountDocument account);
    Mono<Void> deleteById(String id);
    Mono<Boolean> existsByCustomerIdAndAccountType(String customerId, String accountType);
    Mono<AccountDocument> findByAccountNumber(String accountNumber);
    Mono<AccountDocument> findByDebitCardNumber(String cardNumber);
}
