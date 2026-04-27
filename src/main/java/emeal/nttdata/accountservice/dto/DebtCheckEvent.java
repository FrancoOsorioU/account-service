package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
public class DebtCheckEvent {
    private String correlationId;
    private String customerId;
    private Boolean hasOverdueDebt;
}
