package hr.algebra.costsplittingbackend.split.exception;

import hr.algebra.costsplittingbackend.common.ErrorResponse;
import hr.algebra.costsplittingbackend.split.exception.ConsistencyError;
import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Pretvara domenske greške podjele u HTTP odgovore u postojećem ErrorResponse formatu.
 *
 * SOLID - S: HTTP mapiranje je ovdje, a ne u domeni; GlobalExceptionHandler ostaje netaknut.
 * SOLID - O: nove greške podjele dobivaju svoj @ExceptionHandler bez diranja postojećeg koda.
 */
@RestControllerAdvice
public class SplitExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(SplitExceptionHandler.class);

    @ExceptionHandler(SplitInputException.class)
    public ResponseEntity<ErrorResponse> handleInput(SplitInputException e) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(ConsistencyError.class)
    public ResponseEntity<ErrorResponse> handleConsistency(ConsistencyError e) {
        log.error("Nekonzistentna podjela: očekivano={}, dobiveno={}", e.getExpectedCents(), e.getActualCents());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(ErrorResponse.of(
                "CONSISTENCY_ERROR", "Zbroj udjela ne odgovara ukupnom iznosu. Podjela nije spremljena."));
    }
}
