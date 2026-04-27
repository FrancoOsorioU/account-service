package emeal.nttdata.accountservice.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DebitCardDocument {
    private String cardNumber;       // generado automáticamente
    private String cardHolder;       // nombre del titular
    private String expirationDate;   // MM/YY
    private String status;           // ACTIVE, BLOCKED, CANCELLED
    private Instant createdAt;
}
