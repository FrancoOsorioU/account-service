package emeal.nttdata.accountservice.dto;

import emeal.nttdata.accountservice.dto.enumType.LinkedAccountOperationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LinkedDebitCardOperationEvent {
    private String correlationId;
    private LinkedAccountOperationType operationType;
    private String debitCardNumber;
    private String documentNumber;
    private Double amount;
    private String paymentOperationId;
}
