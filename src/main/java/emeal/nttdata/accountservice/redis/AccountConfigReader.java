package emeal.nttdata.accountservice.redis;

import emeal.nttdata.accountservice.dto.AccountConfigCache;
import reactor.core.publisher.Mono;

public interface AccountConfigReader {
    Mono<AccountConfigCache> findByAccountId(String accountId);
    Mono<AccountConfigCache> save(AccountConfigCache cache);
}
