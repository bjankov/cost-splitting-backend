package hr.algebra.costsplittingbackend.split;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.algebra.costsplittingbackend.AbstractApiIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/**
 * INTEGRACIJSKI test (Dev 2): POST /api/split/calculate kroz PRAVI Spring kontekst i sigurnosni filter.
 * Prolazi cijeli lanac Controller -> Builder -> AuditingSplitCalculator (Decorator) -> SplitEngine -> Strategy
 * bez ijednog mocka.
 */
class SplitControllerIntegrationTest extends AbstractApiIntegrationTest {

    @Autowired private AuditingSplitCalculator audit;

    /** JSON lista sudionika sa slučajnim ID-evima i zadanim vrijednostima. */
    private static String participants(long... values) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) sb.append(',');
            sb.append("{\"id\":\"%s\",\"value\":%d}".formatted(UUID.randomUUID(), values[i]));
        }
        return sb.append(']').toString();
    }

    private String body(long total, String mode, String participants) {
        return "{\"totalCents\":%d,\"mode\":\"%s\",\"participants\":%s}".formatted(total, mode, participants);
    }

    @Test
    void equalSplit_distributesRemainderCentsInOrder() throws Exception {
        String token = token("ana@example.com", "Ana");
        long before = audit.successfulCalculations();

        authedPost(token, "/api/split/calculate", body(10000, "EQUAL", participants(0, 0, 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].amountCents").value(3334))
                .andExpect(jsonPath("$[1].amountCents").value(3333))
                .andExpect(jsonPath("$[2].amountCents").value(3333));

        assertEquals(before + 1, audit.successfulCalculations()); // Decorator je doista u lancu
    }

    @Test
    void ratioSplit_isProportionalToWeights() throws Exception {
        String token = token("ana@example.com", "Ana");

        authedPost(token, "/api/split/calculate", body(4000, "RATIO", participants(1, 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amountCents").value(1000))
                .andExpect(jsonPath("$[1].amountCents").value(3000));
    }

    @Test
    void exactSplit_withWrongSum_isRejected() throws Exception {
        String token = token("ana@example.com", "Ana");
        long failedBefore = audit.failedCalculations();

        authedPost(token, "/api/split/calculate", body(1000, "EXACT", participants(100, 100)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EXACT_SUM_MISMATCH"));

        assertEquals(failedBefore + 1, audit.failedCalculations());
    }

    @Test
    void invalidBody_returnsValidationErrors() throws Exception {
        String token = token("ana@example.com", "Ana");

        authedPost(token, "/api/split/calculate", body(-5, "EQUAL", "[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mvc.perform(post("/api/split/calculate").contentType(MediaType.APPLICATION_JSON)
                        .content(body(100, "EQUAL", participants(0))))
                .andExpect(status().isUnauthorized());
    }
}
