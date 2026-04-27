package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.dto.AccountConfigCache;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class AccountConfigCacheService {

    private final ReactiveRedisTemplate<String, AccountConfigCache> redisTemplate;

    public Mono<Void> save(AccountDocument doc) {
        AccountConfigCache cache = AccountConfigCache.builder()
                .accountId(doc.getId())
                .accountNumber(doc.getAccountNumber())
                .maxFreeTransactions(doc.getMaxFreeTransactions())
                .transactionFee(doc.getTransactionFee())
                .allowedMovementDay(doc.getAllowedMovementDay())
                .monthlyMovementLimit(doc.getMonthlyMovementLimit())
                .currentMonthMovements(doc.getCurrentMonthMovements())
                .status(doc.getStatus())
                .hasDebitCard(doc.getDebitCard() != null)
                .debitCardStatus(doc.getDebitCard() != null ? doc.getDebitCard().getStatus() : null)
                .build();

        return redisTemplate.opsForValue()
                .set("account:config:" + doc.getId(), cache)
                .then();
    }

    public Mono<AccountConfigCache> findByProductId(String productId) {
        return redisTemplate.opsForValue()
                .get("account:config:" + productId);
    }

    public Mono<Boolean> delete(String productId) {
        return redisTemplate.delete("account:config:" + productId)
                .map(count -> count > 0);
    }
}