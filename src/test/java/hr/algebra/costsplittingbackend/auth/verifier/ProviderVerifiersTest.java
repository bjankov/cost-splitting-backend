package hr.algebra.costsplittingbackend.auth.verifier;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.auth.OAuthProperties;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * UNIT test (Dev 1): konkretni Creatori (Google, Apple) iz obrasca Factory Method.
 * Pravi decoder se gradi (JWKS adresa se NE poziva dok se ne dekodira ispravan token), a nevažeći
 * token pada prije ikakvog mrežnog poziva.
 */
class ProviderVerifiersTest {

    private final OAuthProperties props =
            new OAuthProperties(new OAuthProperties.Google(List.of("google-client")), new OAuthProperties.Apple("apple-client"));

    @Test
    void googleVerifier_servesGoogleAndRejectsMalformedToken() {
        GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier(props);

        assertEquals(SocialProvider.GOOGLE, verifier.provider());
        assertEquals("INVALID_ID_TOKEN", assertThrows(ApiException.class, () -> verifier.verify("nije-jwt")).getCode());
    }

    @Test
    void appleVerifier_servesAppleAndRejectsMalformedToken() {
        AppleIdTokenVerifier verifier = new AppleIdTokenVerifier(props);

        assertEquals(SocialProvider.APPLE, verifier.provider());
        assertEquals("INVALID_ID_TOKEN", assertThrows(ApiException.class, () -> verifier.verify("nije-jwt")).getCode());
    }
}
