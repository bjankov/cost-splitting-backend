package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.common.ApiException;
import org.springframework.http.HttpStatus;

/*
 * Pomoćna klasa za State obrazac (Developer 3): jedno mjesto za nedopuštene prijelaze,
 * da svako stanje ne ponavlja isti ApiException (409 CONFLICT, kod INVALID_EXPENSE_STATE).
 */
final class StateErrors {

    private StateErrors() {}

    static ApiException illegal(String message) {
        return new ApiException(HttpStatus.CONFLICT, "INVALID_EXPENSE_STATE", message);
    }
}
