package emeal.nttdata.accountservice.service;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class AccountNumberGeneratorImpl implements AccountNumberGenerator {

    @Override
    public String generate() {
        String unique = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 9)
                .toUpperCase();
        return "001-" + unique;
    }
}
