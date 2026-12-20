package hr.algebra.costsplittingbackend.auth.verifier;

import static org.junit.jupiter.api.Assertions.*;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import hr.algebra.costsplittingbackend.auth.VerifiedIdentity;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * UNIT test (Dev 1): Factory Method (ProviderIdTokenVerifier) + Adapter u radu, bez mreže.
 *
 * Pravi Google/Apple dekoderi dohvaćaju javne ključeve s interneta, pa test koristi vlastitu podklasu
 * čija je tvornička metoda createDecoder() vraća decoder s LOKALNIM tajnim ključem, ali s ISTIM provjerama
 * (withValidators). Tokeni se potpisuju tim ključem, pa se cijeli put provjere izvršava stvarnim kodom.
 */
class ProviderIdTokenVerifierTest {

    private static final SecretKey KEY = new SecretKeySpec(
            "unit-test-secret-unit-test-secret-1234".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private static final String ISSUER = "https://accounts.google.com";
    private static final String AUDIENCE = "client-1";

    private final JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(KEY));
    private final AtomicInteger decodersCreated = new AtomicInteger();

    private final ProviderIdTokenVerifier verifier = new ProviderIdTokenVerifier() {
        @Override public SocialProvider provider() { return SocialProvider.GOOGLE; }

        @Override
        protected JwtDecoder createDecoder() {
            decodersCreated.incrementAndGet();
            return withValidators(NimbusJwtDecoder.withSecretKey(KEY).build(), Set.of(ISSUER), Set.of(AUDIENCE));
        }
    };

    private String token(String issuer, List<String> audience, Instant expiresAt, Object emailVerified) {
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .subject("sub-1")
                .issuedAt(expiresAt.minusSeconds(7200))
                .expiresAt(expiresAt)
                .claim("email", "ana@gmail.com")
                .claim("name", "Ana Anić")
                .claim("email_verified", emailVerified);
        if (issuer != null) claims.issuer(issuer);
        if (audience != null) claims.audience(audience);
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();
    }

    private String validToken(Object emailVerified) {
        return token(ISSUER, List.of(AUDIENCE), Instant.now().plusSeconds(600), emailVerified);
    }

    private static void assertRejected(Runnable action) {
        ApiException e = assertThrows(ApiException.class, action::run);
        assertEquals("INVALID_ID_TOKEN", e.getCode());
    }

    @Test
    void validToken_isConvertedThroughAdapterIntoVerifiedIdentity() {
        VerifiedIdentity identity = verifier.verify(validToken(true));

        assertEquals("sub-1", identity.subject());
        assertEquals("ana@gmail.com", identity.email());
        assertEquals("Ana Anić", identity.name());
        assertTrue(identity.emailVerified());
    }

    @Test
    void appleStyleStringClaim_isUnderstood() {
        assertTrue(verifier.verify(validToken("true")).emailVerified());
        assertFalse(verifier.verify(validToken("false")).emailVerified());
    }

    @Test
    void decoderIsCreatedLazilyAndOnlyOnce() {
        assertEquals(0, decodersCreated.get());

        verifier.verify(validToken(true));
        verifier.verify(validToken(true));

        assertEquals(1, decodersCreated.get());
    }

    @Test
    void wrongIssuerIsRejected() {
        assertRejected(() -> verifier.verify(token("https://evil.example", List.of(AUDIENCE), Instant.now().plusSeconds(600), true)));
    }

    @Test
    void missingIssuerIsRejected() {
        assertRejected(() -> verifier.verify(token(null, List.of(AUDIENCE), Instant.now().plusSeconds(600), true)));
    }

    @Test
    void wrongAudienceIsRejected() {
        assertRejected(() -> verifier.verify(token(ISSUER, List.of("tuđi-client"), Instant.now().plusSeconds(600), true)));
    }

    @Test
    void missingAudienceIsRejected() {
        assertRejected(() -> verifier.verify(token(ISSUER, null, Instant.now().plusSeconds(600), true)));
    }

    @Test
    void expiredTokenIsRejected() {
        assertRejected(() -> verifier.verify(token(ISSUER, List.of(AUDIENCE), Instant.now().minusSeconds(3600), true)));
    }

    @Test
    void garbageTokenIsRejected() {
        assertRejected(() -> verifier.verify("ovo-nije-jwt"));
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        SecretKey other = new SecretKeySpec("another-secret-another-secret-123456".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder otherEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(other));
        JwtClaimsSet claims = JwtClaimsSet.builder().subject("x").issuer(ISSUER).audience(List.of(AUDIENCE))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
        String forged = otherEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        assertRejected(() -> verifier.verify(forged));
    }
}
