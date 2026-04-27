package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.document.DebitCardDocument;
import emeal.nttdata.accountservice.dto.AccountConfigCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveValueOperations;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AccountConfigCacheService Test Suite")
class AccountConfigCacheServiceTest {

    @Mock
    private ReactiveRedisTemplate<String, AccountConfigCache> redisTemplate;

    @Mock
    private ReactiveValueOperations<String, AccountConfigCache> valueOperations;

    @InjectMocks
    private AccountConfigCacheService accountConfigCacheService;

    private AccountDocument accountDocument;

    @BeforeEach
    void setUp() {
        DebitCardDocument debitCard = new DebitCardDocument();
        debitCard.setStatus("ACTIVE");

        accountDocument = AccountDocument.builder()
                .id("ACC001")
                .accountNumber("001-123456789")
                .maxFreeTransactions(3)
                .transactionFee(2.5)
                .allowedMovementDay(15)
                .monthlyMovementLimit(10)
                .currentMonthMovements(2)
                .status("ACTIVE")
                .debitCard(debitCard)
                .build();
    }

    @Test
    @DisplayName("save - Should store account config in redis")
    void shouldSaveAccountConfigInRedis() {
        // Arrange
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        ArgumentCaptor<AccountConfigCache> cacheCaptor = ArgumentCaptor.forClass(AccountConfigCache.class);
        when(valueOperations.set(eq("account:config:ACC001"), org.mockito.ArgumentMatchers.any(AccountConfigCache.class)))
                .thenReturn(Mono.just(Boolean.TRUE));

        // Act / Assert
        StepVerifier.create(accountConfigCacheService.save(accountDocument))
                .verifyComplete();

        verify(valueOperations, times(1)).set(eq("account:config:ACC001"), cacheCaptor.capture());

        AccountConfigCache cache = cacheCaptor.getValue();
        assertEquals("ACC001", cache.getAccountId());
        assertEquals("001-123456789", cache.getAccountNumber());
        assertEquals(3, cache.getMaxFreeTransactions());
        assertEquals(2.5, cache.getTransactionFee());
        assertEquals(15, cache.getAllowedMovementDay());
        assertTrue(cache.getHasDebitCard());
        assertEquals("ACTIVE", cache.getDebitCardStatus());
    }

    @Test
    @DisplayName("findByProductId - Should return cached config")
    void shouldFindConfigByProductId() {
        // Arrange
        AccountConfigCache cache = AccountConfigCache.builder().accountId("ACC001").build();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("account:config:ACC001")).thenReturn(Mono.just(cache));

        // Act / Assert
        StepVerifier.create(accountConfigCacheService.findByProductId("ACC001"))
                .expectNext(cache)
                .verifyComplete();
    }

    @Test
    @DisplayName("delete - Should return true when redis key exists and false otherwise")
    void shouldDeleteConfigByProductId() {
        // Arrange
        when(redisTemplate.delete("account:config:ACC001")).thenReturn(Mono.just(1L));
        when(redisTemplate.delete("account:config:ACC002")).thenReturn(Mono.just(0L));

        // Act / Assert
        StepVerifier.create(accountConfigCacheService.delete("ACC001"))
                .expectNext(Boolean.TRUE)
                .verifyComplete();

        StepVerifier.create(accountConfigCacheService.delete("ACC002"))
                .expectNext(Boolean.FALSE)
                .verifyComplete();
    }
}
