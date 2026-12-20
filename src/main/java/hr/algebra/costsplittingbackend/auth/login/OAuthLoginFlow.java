package hr.algebra.costsplittingbackend.auth.login;

import hr.algebra.costsplittingbackend.auth.JwtService;
import hr.algebra.costsplittingbackend.auth.OAuthService;
import hr.algebra.costsplittingbackend.auth.RefreshTokenService;
import hr.algebra.costsplittingbackend.user.User;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Template Method - ConcreteClass "društvena mreža"     [Developer 1 - Auth]
 *
 * Implementira samo korak authenticate(): delegira postojećem OAuthService koji provjeri ID
 * token (IdTokenVerifier -> Factory Method + Adapter) i pronađe ili poveže korisnika.
 * Aktivnost računa i izdavanje tokena odrađuje zajednički kostur u {@link LoginFlow}.
 */
@Component
public class OAuthLoginFlow extends LoginFlow<OAuthCredentials> {

    private final OAuthService oauth;

    public OAuthLoginFlow(JwtService jwt, RefreshTokenService refreshTokens, OAuthService oauth) {
        super(jwt, refreshTokens);
        this.oauth = oauth;
    }

    @Override
    protected User authenticate(OAuthCredentials credentials) {
        return oauth.authenticate(credentials.provider(), credentials.idToken(), credentials.fullName());
    }
}
