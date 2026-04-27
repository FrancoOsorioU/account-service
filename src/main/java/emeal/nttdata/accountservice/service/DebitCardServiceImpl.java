package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.document.AccountDocument;
import emeal.nttdata.accountservice.document.DebitCardDocument;
import emeal.nttdata.accountservice.exception.AccountNotFoundException;
import emeal.nttdata.accountservice.exception.BusinessRuleException;
import emeal.nttdata.accountservice.exception.ServiceUnavailableException;
import emeal.nttdata.accountservice.mapper.AccountMapper;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.port.AccountCachePort;
import emeal.nttdata.accountservice.port.AccountStorePort;
import emeal.nttdata.accountservice.utils.GlobalConstants;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.reactivex.rxjava3.core.Single;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Mono;

@Service
@AllArgsConstructor
public class DebitCardServiceImpl implements DebitCardService {

    private final AccountStorePort store;
    private final AccountMapper mapper;
    private final DebitCardGenerator cardGenerator;
    private final AccountCachePort cachePort;

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackAssign")
    @Override
    public Single<AccountResponse> assignDebitCard(String accountId) {
        return RxJava3Adapter.monoToSingle(
                store.findById(accountId)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(accountId)))
                        .flatMap(account -> {
                            if (account.getDebitCard() != null &&
                                    GlobalConstants.STT_ACTIV.equals(account.getDebitCard().getStatus())) {
                                return Mono.error(new BusinessRuleException(
                                        "La cuenta ya tiene una tarjeta de dÃ©bito activa"));
                            }
                            DebitCardDocument card = mapper.toDebitCard(
                                    account.getCustomerId(),
                                    cardGenerator.generateCardNumber(),
                                    cardGenerator.generateExpiration()
                            );
                            mapper.addDebitCard(account, card);
                            return store.save(account);
                        })
                        .flatMap(saved -> cachePort.save(saved).thenReturn(saved))
        ).map(mapper::toResponse);
    }

    @CircuitBreaker(name = "default", fallbackMethod = "fallbackCancel")
    @Override
    public Single<AccountResponse> cancelDebitCard(String accountId) {
        return RxJava3Adapter.monoToSingle(
                store.findById(accountId)
                        .switchIfEmpty(Mono.error(new AccountNotFoundException(accountId)))
                        .flatMap(account -> {
                            if (account.getDebitCard() == null) {
                                return Mono.error(new BusinessRuleException(
                                        "La cuenta no tiene tarjeta de dÃ©bito"));
                            }

                            if (GlobalConstants.STT_CANCEL.equals(account.getDebitCard().getStatus())) {
                                return Mono.error(new BusinessRuleException(
                                        "La tarjeta de dÃ©bito ya estÃ¡ cancelada"));
                            }

                            account.getDebitCard().setStatus(GlobalConstants.STT_CANCEL);
                            return store.save(account);
                        })
                        .flatMap(saved -> cachePort.save(saved).thenReturn(saved))
        ).map(mapper::toResponse);
    }

    @Override
    public Single<AccountDocument> paymentProcess(String accountId, Double amount) {
        return RxJava3Adapter.monoToSingle(
                Mono.defer(() -> {
                    if (amount == null || amount <= 0) {
                        return Mono.error(new BusinessRuleException(
                                "El monto del pago con tarjeta de dÃ©bito debe ser mayor a 0"));
                    }

                    return store.findById(accountId)
                            .switchIfEmpty(Mono.error(new AccountNotFoundException(accountId)))
                            .flatMap(account -> {
                                if (account.getDebitCard() == null) {
                                    return Mono.error(new BusinessRuleException(
                                            "La cuenta no tiene tarjeta de dÃ©bito asociada"));
                                }

                                if (!GlobalConstants.STT_ACTIV.equals(account.getDebitCard().getStatus())) {
                                    return Mono.error(new BusinessRuleException(
                                            "La tarjeta de dÃ©bito no estÃ¡ activa"));
                                }

                                if (account.getBalance() == null || account.getBalance() < amount) {
                                    return Mono.error(new BusinessRuleException(
                                            "Saldo insuficiente para pago con tarjeta de dÃ©bito"));
                                }

                                account.setBalance(account.getBalance() - amount);
                                return store.save(account)
                                        .flatMap(saved -> cachePort.save(saved).thenReturn(saved));
                            });
                })
        );
    }

    public Single<AccountResponse> fallbackAssign(String id, Exception e) {
        return Single.error(new ServiceUnavailableException("account-service"));
    }

    public Single<AccountResponse> fallbackCancel(String id, Exception e) {
        return Single.error(new ServiceUnavailableException("account-service"));
    }
}
