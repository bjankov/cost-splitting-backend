package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OAuthLoginTest extends AbstractIntegrationTest {

    @MockitoBean IdTokenVerifier verifier;

    private static final String GOOGLE = "/api/auth/oauth/google";
    private static final String APPLE = "/api/auth/oauth/apple";

    private void stub(SocialProvider p, String token, VerifiedIdentity id) {
        when(verifier.verify(eq(p), eq(token))).thenReturn(id);
    }

    private String body(String token) {
        return """
                {"idToken":"%s"}""".formatted(token);
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    @Test
    void firstLogin_createsUserAndIdentity_andReturnsTokens() throws Exception {
        stub(SocialProvider.GOOGLE, "good", new VerifiedIdentity("g-1", "Ivan@Gmail.com", true, "Ivan Horvat"));

        postJson(GOOGLE, body("good"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andExpect(jsonPath("$.refreshToken").isNotEmpty())
            .andExpect(jsonPath("$.user.email").value("ivan@gmail.com"))
            .andExpect(jsonPath("$.user.fullName").value("Ivan Horvat"));

        assertEquals(1, count("users"));
        assertEquals(1, count("social_identities"));
        assertTrue(jdbc.queryForObject("SELECT email_verified FROM users", Boolean.class));
    }

    @Test
    void secondLogin_sameSubject_reusesUser() throws Exception {
        stub(SocialProvider.GOOGLE, "good", new VerifiedIdentity("g-1", "ivan@gmail.com", true, "Ivan"));
        MvcResult first = postJson(GOOGLE, body("good")).andExpect(status().isOk()).andReturn();
        MvcResult second = postJson(GOOGLE, body("good")).andExpect(status().isOk()).andReturn();

        assertEquals(field(first, "$.user.id"), field(second, "$.user.id"));
        assertEquals(1, count("users"));
        assertEquals(1, count("social_identities"));
    }

    @Test
    void differentProvider_sameVerifiedEmail_linksToSameUser() throws Exception {
        stub(SocialProvider.GOOGLE, "g", new VerifiedIdentity("g-1", "ivan@gmail.com", true, "Ivan"));
        stub(SocialProvider.APPLE, "a", new VerifiedIdentity("a-1", "ivan@gmail.com", true, null));

        String id1 = field(postJson(GOOGLE, body("g")).andExpect(status().isOk()).andReturn(), "$.user.id");
        String id2 = field(postJson(APPLE, body("a")).andExpect(status().isOk()).andReturn(), "$.user.id");

        assertEquals(id1, id2);
        assertEquals(1, count("users"));
        assertEquals(2, count("social_identities"));
    }

    @Test
    void existingPasswordAccountWithUnverifiedEmail_isNotLinked() throws Exception {
        postJson("/api/auth/register", """
                {"email":"ivan@gmail.com","password":"Lozinka123","fullName":"Ivan"}""")
            .andExpect(status().isCreated());
        stub(SocialProvider.GOOGLE, "g", new VerifiedIdentity("g-1", "ivan@gmail.com", true, "Ivan"));

        postJson(GOOGLE, body("g"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("ACCOUNT_EXISTS"));
        assertEquals(0, count("social_identities"));
    }

    @Test
    void unverifiedProviderEmail_createsAccountWithoutEmail_neverLinks() throws Exception {
        stub(SocialProvider.GOOGLE, "g", new VerifiedIdentity("g-9", "tudj@gmail.com", false, "X"));

        postJson(GOOGLE, body("g")).andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email").doesNotExist());
        assertEquals(1, count("users"));
    }

    @Test
    void noEmailAndNoName_fallsBackToDefaultName() throws Exception {
        stub(SocialProvider.APPLE, "a", new VerifiedIdentity("a-2", null, false, null));

        postJson(APPLE, body("a")).andExpect(status().isOk())
            .andExpect(jsonPath("$.user.fullName").value("Korisnik"));
    }

    @Test
    void nameHintFromClient_isUsedWhenTokenHasNoName() throws Exception {
        stub(SocialProvider.APPLE, "a", new VerifiedIdentity("a-3", "x@privaterelay.appleid.com", true, null));

        postJson(APPLE, """
                {"idToken":"a","fullName":"Marko Marić"}""")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.fullName").value("Marko Marić"));
    }

    @Test
    void invalidIdToken_unauthorized_andNothingPersisted() throws Exception {
        when(verifier.verify(eq(SocialProvider.GOOGLE), eq("bad")))
                .thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_ID_TOKEN", "Neispravan ID token."));

        postJson(GOOGLE, body("bad")).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_ID_TOKEN"));
        assertEquals(0, count("users"));
    }

    @Test
    void missingIdToken_badRequest() throws Exception {
        postJson(GOOGLE, "{}").andExpect(status().isBadRequest());
    }

    @Test
    void disabledUser_cannotLoginViaOAuth() throws Exception {
        stub(SocialProvider.GOOGLE, "g", new VerifiedIdentity("g-1", "ivan@gmail.com", true, "Ivan"));
        postJson(GOOGLE, body("g")).andExpect(status().isOk());
        jdbc.update("UPDATE users SET enabled = false");

        postJson(GOOGLE, body("g")).andExpect(status().isUnauthorized());
    }

    @Test
    void oauthUser_cannotLoginWithPassword() throws Exception {
        stub(SocialProvider.GOOGLE, "g", new VerifiedIdentity("g-1", "ivan@gmail.com", true, "Ivan"));
        postJson(GOOGLE, body("g")).andExpect(status().isOk());

        postJson("/api/auth/login", """
                {"identifier":"ivan@gmail.com","password":"BilosTo12345"}""")
            .andExpect(status().isUnauthorized());
    }
}