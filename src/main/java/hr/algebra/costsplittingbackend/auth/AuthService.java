package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.auth.dto.AuthResponse;
import hr.algebra.costsplittingbackend.auth.dto.LoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.OAuthLoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.UserResponse;
import hr.algebra.costsplittingbackend.auth.login.LoginFlow;
import hr.algebra.costsplittingbackend.auth.login.OAuthCredentials;
import hr.algebra.costsplittingbackend.auth.login.OAuthLoginFlow;
import hr.algebra.costsplittingbackend.auth.login.PasswordLoginFlow;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import org.springframework.stereotype.Service;

/*
 * IZMJENA POSTOJEĆE KLASE (Developer 1 - Auth)  -  ZAMIJENI CIJELI SADRŽAJ DATOTEKE
 *
 * ŠTO SE PROMIJENILO: login() i loginWithOAuth() više ne sadrže vlastiti tijek, nego
 * delegiraju na {@link LoginFlow} (obrazac Template Method): zajednički kostur prijave
 * (aktivan račun -> izdaj tokene) je u nadklasi, a razlika (lozinka ili ID token providera)
 * u podklasama PasswordLoginFlow i OAuthLoginFlow.
 * Preseljeno: findByIdentifier() i dummyHash (u PasswordLoginFlow), invalidCredentials()
 * (u LoginFlow). refresh() i logout() su nepromijenjeni.
 *
 * Javni API klase je isti, pa AuthController i svi testovi rade bez izmjena.
 */
@Service
public class AuthService {

    private final UserRepository users;
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;
    private final PasswordLoginFlow passwordLogin;
    private final OAuthLoginFlow oauthLogin;

    public AuthService(UserRepository users, JwtService jwt, RefreshTokenService refreshTokens,
                       PasswordLoginFlow passwordLogin, OAuthLoginFlow oauthLogin) {
        this.users = users;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.passwordLogin = passwordLogin;
        this.oauthLogin = oauthLogin;
    }

    public AuthResponse login(LoginRequest req) {
        return passwordLogin.login(req);
    }

    public AuthResponse loginWithOAuth(SocialProvider provider, OAuthLoginRequest req) {
        return oauthLogin.login(new OAuthCredentials(provider, req.idToken(), req.fullName()));
    }

    public AuthResponse refresh(String rawRefreshToken) {
        RefreshTokenService.Rotated rotated = refreshTokens.rotate(rawRefreshToken);
        User user = users.findById(rotated.userId()).filter(User::isEnabled)
                .orElseThrow(LoginFlow::invalidCredentials);
        return new AuthResponse(jwt.createAccessToken(user.getId(), user.getRole()), rotated.refreshToken(),
                "Bearer", jwt.accessTtlSeconds(), UserResponse.from(user));
    }

    public void logout(String rawRefreshToken) {
        refreshTokens.revoke(rawRefreshToken);
    }
}
