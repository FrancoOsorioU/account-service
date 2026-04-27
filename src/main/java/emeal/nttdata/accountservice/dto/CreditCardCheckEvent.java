package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class CreditCardCheckEvent {
    private String correlationId;
    private String customerId;
    private Boolean hasCard;
}
