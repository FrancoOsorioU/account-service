package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditDebtResponse {
    private String correlationId;
    private String customerId;
    private Boolean success;
    private String message;
    private Boolean hasExpiredDebt;
}
