package emeal.nttdata.accountservice.exception;

import emeal.nttdata.accountservice.utils.GlobalConstants;
import org.springframework.http.HttpStatus;

public class ServiceUnavailableException extends BaseException  {
    public ServiceUnavailableException(String serviceName) {
        super(GlobalConstants.MSJ_SERV_UNAV + serviceName, HttpStatus.SERVICE_UNAVAILABLE.value());
    }

}
