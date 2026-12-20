package hr.algebra.costsplittingbackend.common;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.relational.core.conversion.DbActionExecutionException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

/** UNIT test (Dev 1): GlobalExceptionHandler. Bez Springa; iznimke se grade ručno, a DbActionExecutionException je mock. */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @SuppressWarnings("unused")
    private void target(String body) {}

    @Test
    void apiException_keepsStatusCodeAndMessage() {
        ResponseEntity<ErrorResponse> response =
                handler.handleApi(new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Zauzeto."));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("EMAIL_TAKEN", response.getBody().code());
        assertEquals("Zauzeto.", response.getBody().message());
        assertNull(response.getBody().fieldErrors());
    }

    @Test
    void validationErrors_areMappedByFieldAndFirstMessageWins() throws Exception {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new FieldError("request", "email", "Neispravan email."));
        binding.addError(new FieldError("request", "email", "Druga poruka."));
        binding.addError(new FieldError("request", "password", "Lozinka je obavezna."));
        Method method = getClass().getDeclaredMethod("target", String.class);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(new MethodParameter(method, 0), binding);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("VALIDATION_ERROR", response.getBody().code());
        assertEquals("Neispravan email.", response.getBody().fieldErrors().get("email"));
        assertEquals("Lozinka je obavezna.", response.getBody().fieldErrors().get("password"));
        assertEquals(2, response.getBody().fieldErrors().size());
    }

    @Test
    void unreadableBody_is400MalformedRequest() {
        ResponseEntity<ErrorResponse> response =
                handler.handleUnreadable(new HttpMessageNotReadableException("x", mock(HttpInputMessage.class)));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("MALFORMED_REQUEST", response.getBody().code());
    }

    @Test
    void dataIntegrityViolation_is409Conflict() {
        ResponseEntity<ErrorResponse> response = handler.handleConflict(new DataIntegrityViolationException("duplicate key"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("CONFLICT", response.getBody().code());
    }

    @Test
    void dbActionFailureCausedByIntegrityViolation_is409() {
        DbActionExecutionException exception = mock(DbActionExecutionException.class);
        when(exception.getCause()).thenReturn(new DataIntegrityViolationException("duplicate key"));

        assertEquals(HttpStatus.CONFLICT, handler.handleDbAction(exception).getStatusCode());
    }

    @Test
    void dbActionFailureWithOtherCause_isRethrown() {
        DbActionExecutionException exception = mock(DbActionExecutionException.class);
        when(exception.getCause()).thenReturn(new IllegalStateException("nešto drugo"));

        assertSame(exception, assertThrows(DbActionExecutionException.class, () -> handler.handleDbAction(exception)));
    }
}
