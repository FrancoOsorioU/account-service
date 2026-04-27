package emeal.nttdata.accountservice.service;

import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DebitCardNumberGenerator implements DebitCardGenerator {
    @Override
    public String generateCardNumber() {
        return "4532-" + String.format("%04d", (int) (Math.random() * 10000))
                + "-" + String.format("%04d", (int) (Math.random() * 10000))
                + "-" + String.format("%04d", (int) (Math.random() * 10000));
    }

    @Override
    public String generateExpiration() {
        LocalDate expiry = LocalDate.now().plusYears(3);
        return String.format("%02d/%02d", expiry.getMonthValue(), expiry.getYear() % 100);
    }
}
