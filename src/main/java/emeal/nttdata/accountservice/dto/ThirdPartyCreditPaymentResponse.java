package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ThirdPartyCreditPaymentResponse {
    private String correlationId;
    private String creditId;
    private Double amount;
    private Boolean success;
    private String accountId;
    private String errorMessage;
}
