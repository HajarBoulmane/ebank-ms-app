package ma.enset.creditservice.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class CreditAlreadyProcessedException extends RuntimeException {
    public CreditAlreadyProcessedException(String reference) {
        super("La demande " + reference + " est déjà traitée, sa décision ne peut pas être modifiée");
    }
}
