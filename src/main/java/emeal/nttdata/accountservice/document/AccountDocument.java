package emeal.nttdata.accountservice.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "account")
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class AccountDocument {
    @Id
    private String id;
    @Indexed(unique = true)
    private String accountNumber;
    private String customerId;
    private String accountType;
    private String currency;
    private Double balance;
    private Integer monthlyMovementLimit;
    private Integer currentMonthMovements;
    private Double maintenanceFee;
    private Integer allowedMovementDay;
    private Integer maxFreeTransactions;
    private Double transactionFee;
    private List<String> holders;
    private List<String> authorizedSigners;
    private String status;
    private Integer movementMonth;
    private Integer movementYear;
    private Instant createdAt;
    private DebitCardDocument debitCard;
}
