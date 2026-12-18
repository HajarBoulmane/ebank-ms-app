package ma.enset.creditservice.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class InvalidDecisionException extends RuntimeException {
    public InvalidDecisionException() {
        super("La décision doit être ACCEPTED ou REFUSED");
    }
}
