package hr.algebra.costsplittingbackend.auth.verifier;

import hr.algebra.costsplittingbackend.auth.OAuthProperties;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import java.util.Set;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Factory Method - ConcreteCreator za Google   [Developer 1 - Auth]
 *
 * Jedina odgovornost: znati KAKO se gradi decoder za Google (JWKS adresa, dopušteni
 * issueri, naši Google client ID-evi iz konfiguracije). Sve ostalo nasljeđuje od
 * {@link ProviderIdTokenVerifier}. Vidi tamo cijelo objašnjenje.
 */
@Component
public class GoogleIdTokenVerifier extends ProviderIdTokenVerifier {

    private static final String JWKS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");

    private final Set<String> audiences;

    public GoogleIdTokenVerifier(OAuthProperties props) {
        this.audiences = Set.copyOf(props.google().clientIds());
    }

    @Override
    public SocialProvider provider() {
        return SocialProvider.GOOGLE;
    }

    @Override
    protected JwtDecoder createDecoder() {
        return buildDecoder(JWKS, ISSUERS, audiences);
    }
}
