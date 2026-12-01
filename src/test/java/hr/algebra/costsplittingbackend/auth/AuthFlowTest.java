package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthFlowTest extends AbstractIntegrationTest {

    @BeforeEach
    void registerUser() throws Exception {
        postJson("/api/auth/register", """
                {"email":"ana@example.com","phone":"+385912345678","password":"Lozinka123","fullName":"Ana"}""")
            .andExpect(status().isCreated());
    }

    private MvcResult login(String identifier, String password) throws Exception {
        return postJson("/api/auth/login", """
                {"identifier":"%s","password":"%s"}""".formatted(identifier, password))
                .andExpect(status().isOk()).andReturn();
    }

    private String refreshBody(String token) {
        return """
                {"refreshToken":"%s"}""".formatted(token);
    }

    // ---------- login ----------

    @Test
    void loginWithEmail_returnsTokens() throws Exception {
        MvcResult r = login("ana@example.com", "Lozinka123");
        assertEquals("Bearer", field(r, "$.tokenType"));
        assertEquals("900", field(r, "$.expiresIn"));
        assertFalse(field(r, "$.accessToken").isBlank());
        assertFalse(field(r, "$.refreshToken").isBlank());
    }

    @Test
    void loginWithEmail_isCaseInsensitive() throws Exception {
        login("ANA@Example.com", "Lozinka123");
    }

    @Test
    void loginWithPhone_works() throws Exception {
        login("+385 91 234 5678", "Lozinka123");
    }

    @Test
    void wrongPassword_unauthorized() throws Exception {
        postJson("/api/auth/login", """
                {"identifier":"ana@example.com","password":"Kriva12345"}""")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void unknownUser_getsSameResponseAsWrongPassword() throws Exception {
        postJson("/api/auth/login", """
                {"identifier":"nepoznat@example.com","password":"Lozinka123"}""")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void malformedPhoneIdentifier_unauthorizedNotBadRequest() throws Exception {
        postJson("/api/auth/login", """
                {"identifier":"12345","password":"Lozinka123"}""")
            .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledUser_cannotLogin() throws Exception {
        jdbc.update("UPDATE users SET enabled = false WHERE email = 'ana@example.com'");
        postJson("/api/auth/login", """
                {"identifier":"ana@example.com","password":"Lozinka123"}""")
            .andExpect(status().isUnauthorized());
    }

    @Test
    void blankFields_badRequest() throws Exception {
        postJson("/api/auth/login", """
                {"identifier":"","password":""}""").andExpect(status().isBadRequest());
    }

    // ---------- access token ----------

    @Test
    void me_withValidToken_ok() throws Exception {
        String access = field(login("ana@example.com", "Lozinka123"), "$.accessToken");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + access))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("ana@example.com"));
    }

    @Test
    void me_withoutToken_unauthorized() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void me_withGarbageToken_unauthorized() throws Exception {
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer garbage"))
            .andExpect(status().isUnauthorized());
    }

    // ---------- refresh ----------

    @Test
    void refresh_rotatesToken() throws Exception {
        String r1 = field(login("ana@example.com", "Lozinka123"), "$.refreshToken");
        MvcResult second = postJson("/api/auth/refresh", refreshBody(r1)).andExpect(status().isOk()).andReturn();
        assertNotEquals(r1, field(second, "$.refreshToken"));
        assertFalse(field(second, "$.accessToken").isBlank());
    }

    @Test
    void refresh_reuseOfOldToken_revokesWholeFamily() throws Exception {
        String r1 = field(login("ana@example.com", "Lozinka123"), "$.refreshToken");
        String r2 = field(postJson("/api/auth/refresh", refreshBody(r1)).andExpect(status().isOk()).andReturn(),
                "$.refreshToken");

        postJson("/api/auth/refresh", refreshBody(r1)).andExpect(status().isUnauthorized()); // reuse
        postJson("/api/auth/refresh", refreshBody(r2)).andExpect(status().isUnauthorized()); // obitelj poništena
    }

    @Test
    void refresh_unknownToken_unauthorized() throws Exception {
        postJson("/api/auth/refresh", refreshBody("nepostojeci-token"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void refresh_expiredToken_unauthorized() throws Exception {
        String r1 = field(login("ana@example.com", "Lozinka123"), "$.refreshToken");
        jdbc.update("UPDATE refresh_tokens SET expires_at = now() - interval '1 minute'");
        postJson("/api/auth/refresh", refreshBody(r1)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenIsStoredOnlyAsHash() throws Exception {
        String raw = field(login("ana@example.com", "Lozinka123"), "$.refreshToken");
        Integer matches = jdbc.queryForObject(
                "SELECT count(*) FROM refresh_tokens WHERE token_hash = ?", Integer.class, raw);
        assertEquals(0, matches);
    }

    // ---------- logout ----------

    @Test
    void logout_revokesRefreshToken() throws Exception {
        String r1 = field(login("ana@example.com", "Lozinka123"), "$.refreshToken");
        postJson("/api/auth/logout", refreshBody(r1)).andExpect(status().isNoContent());
        postJson("/api/auth/refresh", refreshBody(r1)).andExpect(status().isUnauthorized());
    }

    @Test
    void logout_withUnknownToken_isIdempotent() throws Exception {
        postJson("/api/auth/logout", refreshBody("nepoznat")).andExpect(status().isNoContent());
    }
}