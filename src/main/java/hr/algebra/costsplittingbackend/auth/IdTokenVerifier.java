package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.auth.verifier.ProviderIdTokenVerifier;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/*
 * IZMJENA POSTOJEĆE KLASE (Developer 1 - Auth)  -  ZAMIJENI CIJELI SADRŽAJ DATOTEKE
 *
 * ŠTO SE PROMIJENILO: ova klasa više NE gradi decodere i nema switch po provideru.
 * To je preseljeno u podklase {@link ProviderIdTokenVerifier} (obrazac Factory Method).
 * Ovdje ostaje samo "recepcija": Spring ubrizga SVE verifiere (List<...>), složimo ih
 * u mapu po SocialProvideru i delegiramo.
 *
 * ZAŠTO JE JAVNI API ISTI: OAuthService i OAuthLoginTest (@MockitoBean IdTokenVerifier)
 * koriste verify(SocialProvider, String), pa se ništa drugo ne mora mijenjati.
 *
 * Novi provider = nova podklasa ProviderIdTokenVerifier. Ova klasa se ne dira.
 */
@Component
public class IdTokenVerifier {

    private final Map<SocialProvider, ProviderIdTokenVerifier> verifiers;

    public IdTokenVerifier(List<ProviderIdTokenVerifier> all) {
        Map<SocialProvider, ProviderIdTokenVerifier> byProvider = new EnumMap<>(SocialProvider.class);
        for (ProviderIdTokenVerifier v : all) {
            if (byProvider.put(v.provider(), v) != null) {
                throw new IllegalStateException("Više verifiera za providera " + v.provider());
            }
        }
        this.verifiers = Collections.unmodifiableMap(byProvider);
    }

    public VerifiedIdentity verify(SocialProvider provider, String idToken) {
        ProviderIdTokenVerifier verifier = verifiers.get(provider);
        if (verifier == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_PROVIDER",
                    "Provider nije podržan: " + provider);
        }
        return verifier.verify(idToken);
    }
}
