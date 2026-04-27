package emeal.nttdata.accountservice.service;

import emeal.nttdata.accountservice.dto.LinkDebitCardEvent;
import emeal.nttdata.accountservice.dto.LinkDebitCardResponseEvent;
import io.reactivex.rxjava3.core.Single;

public interface YankiDebitCardValidationService {
    Single<LinkDebitCardResponseEvent> validateLinkDebitCard(String correlationId, LinkDebitCardEvent event);
}
