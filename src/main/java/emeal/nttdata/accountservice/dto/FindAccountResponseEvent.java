package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FindAccountResponseEvent {
    private String correlationId;
    private Boolean success;
    private String message;
    private String accountId;
    private String accountNumber;
    private Integer maxFreeTransactions;
    private Double transactionFee;
    private Integer allowedMovementDay;
    private Integer monthlyMovementLimit;
    private Integer currentMonthMovements;
    private String status;
    private Boolean hasDebitCard;
    private String debitCardStatus;
}
