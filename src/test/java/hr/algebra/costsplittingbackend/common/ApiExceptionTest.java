package hr.algebra.costsplittingbackend.common;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** UNIT test (Dev 1): ApiException i ErrorResponse (zajednički model grešaka). */
class ApiExceptionTest {

    @Test
    void carriesStatusCodeAndMessage() {
        ApiException e = new ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Nema.");

        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertEquals("NOT_FOUND", e.getCode());
        assertEquals("Nema.", e.getMessage());
    }

    @Test
    void errorResponseOf_hasNoFieldErrors() {
        ErrorResponse response = ErrorResponse.of("X", "poruka");

        assertEquals("X", response.code());
        assertEquals("poruka", response.message());
        assertNull(response.fieldErrors());
    }
}
