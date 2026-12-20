package hr.algebra.costsplittingbackend.auth.verifier;

import hr.algebra.costsplittingbackend.auth.OAuthProperties;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import java.util.Set;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Factory Method - ConcreteCreator za Apple    [Developer 1 - Auth]
 *
 * Isto kao Google, ali s Appleovim JWKS-om, issuerom i našim Apple client ID-em.
 * Vidi {@link ProviderIdTokenVerifier}.
 */
@Component
public class AppleIdTokenVerifier extends ProviderIdTokenVerifier {

    private static final String JWKS = "https://appleid.apple.com/auth/keys";
    private static final Set<String> ISSUERS = Set.of("https://appleid.apple.com");

    private final Set<String> audiences;

    public AppleIdTokenVerifier(OAuthProperties props) {
        this.audiences = Set.of(props.apple().clientId());
    }

    @Override
    public SocialProvider provider() {
        return SocialProvider.APPLE;
    }

    @Override
    protected JwtDecoder createDecoder() {
        return buildDecoder(JWKS, ISSUERS, audiences);
    }
}
