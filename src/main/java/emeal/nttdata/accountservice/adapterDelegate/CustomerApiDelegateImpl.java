package emeal.nttdata.accountservice.adapterDelegate;

import emeal.nttdata.accountservice.api.AccountsApiDelegate;
import emeal.nttdata.accountservice.model.AccountMovementRequest;
import emeal.nttdata.accountservice.model.AccountRequest;
import emeal.nttdata.accountservice.model.AccountResponse;
import emeal.nttdata.accountservice.model.DebitCardPaymentRequest;
import emeal.nttdata.accountservice.model.SameCustomerTransferRequest;
import emeal.nttdata.accountservice.model.ThirdPartyCreditPaymentRequest;
import emeal.nttdata.accountservice.model.ThirdPartyTransferRequest;
import emeal.nttdata.accountservice.model.TransferResponse;
import emeal.nttdata.accountservice.service.AccountService;
import emeal.nttdata.accountservice.service.DebitCardService;
import emeal.nttdata.accountservice.service.ReactiveResilienceExecutor;
import io.reactivex.rxjava3.core.BackpressureStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.adapter.rxjava.RxJava3Adapter;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class CustomerApiDelegateImpl implements AccountsApiDelegate {

    private final AccountService accountService;
    private final DebitCardService debitCardService;
    private final ReactiveResilienceExecutor resilienceExecutor;

    @Override
    public Mono<ResponseEntity<AccountResponse>> payThirdPartyCredit(
            String id,
            Mono<ThirdPartyCreditPaymentRequest> thirdPartyCreditPaymentRequest,
            ServerWebExchange exchange) {

        return thirdPartyCreditPaymentRequest
                .flatMap(request ->
                        Mono.fromCompletionStage(
                                accountService.payThirdPartyCredit(
                                        id,
                                        request,
                                        java.util.UUID.randomUUID().toString()
                                ).toCompletionStage()
                        )
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> payWithDebitCard(
            String id,
            Mono<DebitCardPaymentRequest> debitCardPaymentRequest,
            ServerWebExchange exchange) {

        return debitCardPaymentRequest
                .flatMap(request ->
                        Mono.fromCompletionStage(
                                accountService.payWithDebitCard(id, request)
                                        .toCompletionStage()
                        )
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<TransferResponse>> transferBetweenOwnAccounts(
            Mono<SameCustomerTransferRequest> sameCustomerTransferRequest,
            ServerWebExchange exchange) {

        return sameCustomerTransferRequest
                .flatMap(request ->
                        Mono.fromCompletionStage(
                                accountService.transferBetweenOwnAccounts(request)
                                        .toCompletionStage()
                        )
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<TransferResponse>> transferToThirdParty(
            Mono<ThirdPartyTransferRequest> thirdPartyTransferRequest,
            ServerWebExchange exchange) {

        return thirdPartyTransferRequest
                .flatMap(request ->
                        Mono.fromCompletionStage(
                                accountService.transferToThirdParty(request)
                                        .toCompletionStage()
                        )
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> withdrawFromAccount(
            String id,
            Mono<AccountMovementRequest> accountMovementRequest,
            ServerWebExchange exchange) {

        return accountMovementRequest
                .flatMap(request ->
                        RxJava3Adapter.singleToMono(accountService.withdrawFromAccount(id, request))
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }
    @Override
    public Mono<ResponseEntity<AccountResponse>> depositToAccount(
            String id,
            Mono<AccountMovementRequest> accountMovementRequest,
            ServerWebExchange exchange) {

        return accountMovementRequest
                .flatMap(request ->
                        Mono.fromCompletionStage(
                                accountService.depositToAccount(id, request)
                                        .toCompletionStage()
                        )
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> createAccount(
            Mono<AccountRequest> accountRequest,
            ServerWebExchange exchange) {

        return accountRequest
                .flatMap(request ->
                        Mono.fromCompletionStage(
                                accountService.createAccount(request)
                                        .toCompletionStage()
                        )
                )
                .transform(resilienceExecutor::runMono)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> findAccountById(
            String id,
            ServerWebExchange exchange) {

        return Mono.fromCompletionStage(
                        accountService.findAccountById(id)
                                .toCompletionStage()
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<Flux<AccountResponse>>> findAllAccounts(
            ServerWebExchange exchange) {

        Flux<AccountResponse> flux = resilienceExecutor.runFlux(
                RxJava3Adapter.observableToFlux(
                        accountService.findAllAccounts(),
                        BackpressureStrategy.BUFFER
                )
        );
        return Mono.just(ResponseEntity.ok(flux));
    }

    @Override
    public Mono<ResponseEntity<Flux<AccountResponse>>> findAccountsByCustomerId(
            String customerId,
            ServerWebExchange exchange) {

        Flux<AccountResponse> flux = resilienceExecutor.runFlux(
                RxJava3Adapter.observableToFlux(
                        accountService.findAccountsByCustomerId(customerId),
                        BackpressureStrategy.BUFFER
                )
        );
        return Mono.just(ResponseEntity.ok(flux));
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> updateAccount(
            String id,
            Mono<AccountRequest> accountRequest,
            ServerWebExchange exchange) {

        return accountRequest
                .flatMap(request ->
                        Mono.fromCompletionStage(
                                accountService.updateAccount(id, request)
                                        .toCompletionStage()
                        )
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<Void>> deleteAccount(
            String id,
            ServerWebExchange exchange) {

        return resilienceExecutor.runMono(
                        RxJava3Adapter.completableToMono(accountService.deleteAccount(id))
                )
                .thenReturn(ResponseEntity.<Void>noContent().build());
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> assignDebitCard(
            String id,
            ServerWebExchange exchange) {

        return Mono.fromCompletionStage(
                        debitCardService.assignDebitCard(id)
                                .toCompletionStage()
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }

    @Override
    public Mono<ResponseEntity<AccountResponse>> cancelDebitCard(
            String id,
            ServerWebExchange exchange) {

        return Mono.fromCompletionStage(
                        debitCardService.cancelDebitCard(id)
                                .toCompletionStage()
                )
                .transform(resilienceExecutor::runMono)
                .map(ResponseEntity::ok);
    }
}
