package emeal.nttdata.accountservice.exception;

import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.springframework.http.HttpStatus;

public class AccountNotFoundException extends BaseException {

        public AccountNotFoundException(String id) {
            super(GlobalConstants.MSJ_NOEXISTE_ACCOUNT + id, HttpStatus.NOT_FOUND.value()); // 404
        }
}
