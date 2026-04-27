package emeal.nttdata.accountservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThirdPartyCreditPaymentEvent {
    private String correlationId;
    private String customerId;
    private String accountId;
    private String creditId;
    private Double amount;
    private String description;
    private Instant createdAt;
}
