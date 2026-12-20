package hr.algebra.costsplittingbackend.auth.verifier;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

/** Adapter (Developer 1): razlike u claimovima Googlea i Applea nestaju iza IdentityAssertion. */
class JwtIdentityAdapterTest {

    private static Jwt jwt(Object emailVerified) {
        return Jwt.withTokenValue("token").header("alg", "RS256").subject("sub-1")
                .claim("email", "ivan@gmail.com").claim("name", "Ivan")
                .claim("email_verified", emailVerified).build();
    }

    @Test
    void googleBooleanClaim() {
        IdentityAssertion a = new JwtIdentityAdapter(jwt(true));
        assertEquals("sub-1", a.subject());
        assertEquals("ivan@gmail.com", a.email());
        assertEquals("Ivan", a.name());
        assertTrue(a.emailVerified());
    }

    @Test
    void appleStringClaim() {
        assertTrue(new JwtIdentityAdapter(jwt("true")).emailVerified());
        assertFalse(new JwtIdentityAdapter(jwt("false")).emailVerified());
    }

    @Test
    void missingClaimMeansNotVerified() {
        Jwt noClaim = Jwt.withTokenValue("t").header("alg", "RS256").subject("s").build();
        assertFalse(new JwtIdentityAdapter(noClaim).emailVerified());
    }
}
