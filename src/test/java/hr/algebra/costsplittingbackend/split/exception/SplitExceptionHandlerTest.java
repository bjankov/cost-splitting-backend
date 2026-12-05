package hr.algebra.costsplittingbackend.split.exception;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class SplitExceptionHandlerTest {

    private final SplitExceptionHandler handler = new SplitExceptionHandler();

    @Test
    void consistencyErrorBecomes422WithUserMessageAndNoInternalNumbers() {
        var response = handler.handleConsistency(new ConsistencyError(1000, 999));
        assertEquals(HttpStatus.UNPROCESSABLE_CONTENT, response.getStatusCode());
        assertEquals("CONSISTENCY_ERROR", response.getBody().code());
        assertFalse(response.getBody().message().contains("999"));
    }

    @Test
    void inputErrorBecomes400WithItsOwnCode() {
        var response = handler.handleInput(new SplitInputException("INVALID_WEIGHT", "Težina mora biti veća od nule."));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("INVALID_WEIGHT", response.getBody().code());
    }
}
