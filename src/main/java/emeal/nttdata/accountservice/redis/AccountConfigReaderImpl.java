package emeal.nttdata.accountservice.redis;

import emeal.nttdata.accountservice.dto.AccountConfigCache;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AccountConfigReaderImpl implements AccountConfigReader {

    private static final String PREFIX = "account:config:";

    private final ReactiveRedisTemplate<String, AccountConfigCache> redisTemplate;

    @Override
    public Mono<AccountConfigCache> findByAccountId(String accountId) {
        return redisTemplate.opsForValue()
                .get(PREFIX + accountId);
    }

    @Override
    public Mono<AccountConfigCache> save(AccountConfigCache cache) {
        return redisTemplate.opsForValue()
                .set(PREFIX + cache.getAccountId(), cache, Duration.ofMinutes(10))
                .map(saved -> cache)
                .onErrorResume(ex -> Mono.just(cache));
    }
}
