package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DebitCardPaymentEvent {

    private  String correlationId;
    private String accountId;
    private Double amount;
    private Boolean success;
    private String errorMessage;

}
