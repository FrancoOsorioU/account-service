package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TransferEvent {
    private String correlationId;
    private String sourceAccountNumber;
    private String targetAccountNumber;
    private Double amount;
    private Boolean success;
    private String errorMessage;
}