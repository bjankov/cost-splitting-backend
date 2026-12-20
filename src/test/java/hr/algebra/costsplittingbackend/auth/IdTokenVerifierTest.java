package hr.algebra.costsplittingbackend.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.auth.verifier.ProviderIdTokenVerifier;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

/** UNIT test (Dev 1): IdTokenVerifier (registar verifiera). Pojedinačni verifieri su mockovi. */
class IdTokenVerifierTest {

    private static ProviderIdTokenVerifier verifierFor(SocialProvider provider, VerifiedIdentity result) {
        ProviderIdTokenVerifier verifier = mock(ProviderIdTokenVerifier.class);
        when(verifier.provider()).thenReturn(provider);
        when(verifier.verify("token")).thenReturn(result);
        return verifier;
    }

    @Test
    void delegatesToVerifierOfTheRequestedProvider() {
        VerifiedIdentity google = new VerifiedIdentity("g", "g@x.hr", true, "G");
        VerifiedIdentity apple = new VerifiedIdentity("a", "a@x.hr", true, "A");
        IdTokenVerifier registry = new IdTokenVerifier(List.of(
                verifierFor(SocialProvider.GOOGLE, google), verifierFor(SocialProvider.APPLE, apple)));

        assertSame(google, registry.verify(SocialProvider.GOOGLE, "token"));
        assertSame(apple, registry.verify(SocialProvider.APPLE, "token"));
    }

    @Test
    void unsupportedProviderIs400() {
        IdTokenVerifier registry = new IdTokenVerifier(List.of(verifierFor(SocialProvider.GOOGLE, null)));

        ApiException e = assertThrows(ApiException.class, () -> registry.verify(SocialProvider.APPLE, "token"));

        assertEquals("UNSUPPORTED_PROVIDER", e.getCode());
    }

    @Test
    void duplicateVerifiersForOneProviderFailFastAtStartup() {
        List<ProviderIdTokenVerifier> duplicates = List.of(
                verifierFor(SocialProvider.GOOGLE, null), verifierFor(SocialProvider.GOOGLE, null));

        assertThrows(IllegalStateException.class, () -> new IdTokenVerifier(duplicates));
    }
}
