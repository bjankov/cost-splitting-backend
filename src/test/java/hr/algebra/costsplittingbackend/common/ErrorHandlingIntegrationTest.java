package hr.algebra.costsplittingbackend.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import hr.algebra.costsplittingbackend.AbstractApiIntegrationTest;
import org.junit.jupiter.api.Test;

/** INTEGRACIJSKI test (Dev 1): zajednička obrada grešaka (GlobalExceptionHandler) i sigurnost kroz pravi HTTP sloj. */
class ErrorHandlingIntegrationTest extends AbstractApiIntegrationTest {

    @Test
    void malformedJsonIs400() throws Exception {
        postJson("/api/auth/register", "{ovo nije json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void validationErrorsListFieldsWithMessages() throws Exception {
        postJson("/api/auth/register", """
                {"email":"nije-email","password":"kratko","fullName":""}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void protectedRoutesRejectMissingOrBrokenTokens() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer neispravan.token.ovdje"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsTheAuthenticatedUser() throws Exception {
        String token = token("ana@example.com", "Ana Anić");

        authedGet(token, "/api/auth/me").andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.fullName").value("Ana Anić"));
    }
}
