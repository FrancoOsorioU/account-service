package emeal.nttdata.accountservice.port;

import emeal.nttdata.accountservice.document.AccountDocument;
import reactor.core.publisher.Mono;

public interface AccountCachePort {
    Mono<Void> save(AccountDocument account);
}
