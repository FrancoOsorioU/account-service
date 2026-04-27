package emeal.nttdata.accountservice.redis;

import emeal.nttdata.accountservice.dto.CustomerCache;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class CustomerConfigReaderImpl implements CustomerConfigReader {

    private static final String PREFIX = "customer:config:";

    private final ReactiveRedisTemplate<String, CustomerCache> redisTemplate;

    @Override
    public Mono<CustomerCache> findById(String accountId) {
        return redisTemplate.opsForValue()
                .get(PREFIX + accountId);
    }

    @Override
    public Mono<CustomerCache> save(CustomerCache cache) {
        return redisTemplate.opsForValue()
                .set(PREFIX + cache.getCustomerId(), cache)
                .map(saved -> cache)
                .onErrorResume(ex -> Mono.just(cache));
    }


}
