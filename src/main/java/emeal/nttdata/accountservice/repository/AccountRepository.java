package emeal.nttdata.accountservice.repository;

import emeal.nttdata.accountservice.document.AccountDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Repository
public interface AccountRepository extends ReactiveMongoRepository<AccountDocument,String> {

    Flux<AccountDocument> findByCustomerId(String customerId);

    Mono<Boolean> existsByCustomerIdAndAccountType(String customerId, String accountType);

    Mono<AccountDocument> findByAccountNumber(String accountNumber);

    Mono<AccountDocument> findByDebitCardCardNumber(String cardNumber);

}
