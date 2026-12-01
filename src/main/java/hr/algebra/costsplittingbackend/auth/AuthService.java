package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.auth.dto.AuthResponse;
import hr.algebra.costsplittingbackend.auth.dto.LoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.OAuthLoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.UserResponse;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.common.IdentifierNormalizer;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;
    private final OAuthService oauth;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       RefreshTokenService refreshTokens, OAuthService oauth) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
        this.oauth = oauth;
        this.dummyHash = encoder.encode("dummy-password-for-timing");
    }

    public AuthResponse login(LoginRequest req) {
        User user = findByIdentifier(req.identifier());
        boolean hasPassword = user != null && user.getPasswordHash() != null;
        boolean matches = encoder.matches(req.password(), hasPassword ? user.getPasswordHash() : dummyHash);
        if (!hasPassword || !matches || !user.isEnabled()) {
            throw invalidCredentials();
        }
        return issueTokens(user);
    }

    public AuthResponse loginWithOAuth(SocialProvider provider, OAuthLoginRequest req) {
        User user = oauth.authenticate(provider, req.idToken(), req.fullName());
        if (!user.isEnabled()) {
            throw invalidCredentials();
        }
        return issueTokens(user);
    }

    public AuthResponse refresh(String rawRefreshToken) {
        RefreshTokenService.Rotated rotated = refreshTokens.rotate(rawRefreshToken);
        User user = users.findById(rotated.userId()).filter(User::isEnabled)
                .orElseThrow(AuthService::invalidCredentials);
        return toResponse(user, rotated.refreshToken());
    }

    public void logout(String rawRefreshToken) {
        refreshTokens.revoke(rawRefreshToken);
    }

    private AuthResponse issueTokens(User user) {
        return toResponse(user, refreshTokens.issue(user.getId()));
    }

    private AuthResponse toResponse(User user, String refreshToken) {
        return new AuthResponse(jwt.createAccessToken(user.getId(), user.getRole()), refreshToken,
                "Bearer", jwt.accessTtlSeconds(), UserResponse.from(user));
    }

    private User findByIdentifier(String identifier) {
        try {
            String id = identifier.trim();
            return (id.contains("@")
                    ? users.findByEmail(IdentifierNormalizer.email(id))
                    : users.findByPhone(IdentifierNormalizer.phone(id))).orElse(null);
        } catch (ApiException invalidPhoneFormat) {
            return null;
        }
    }

    static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Neispravni podaci za prijavu.");
    }
}