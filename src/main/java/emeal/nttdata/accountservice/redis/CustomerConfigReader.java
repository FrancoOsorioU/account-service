package emeal.nttdata.accountservice.redis;

import emeal.nttdata.accountservice.dto.CustomerCache;
import reactor.core.publisher.Mono;

public interface CustomerConfigReader {
    Mono<CustomerCache> findById(String accountId);
    Mono<CustomerCache> save(CustomerCache cache);
}
