package emeal.nttdata.accountservice.adapter;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.port.AccountCachePort;
import emeal.nttdata.accountservice.service.AccountConfigCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class RedisAccountCacheAdapter implements AccountCachePort {

    private final AccountConfigCacheService cacheService;

    @Override
    public Mono<Void> save(AccountDocument account) {
        return cacheService.save(account);
    }
}
