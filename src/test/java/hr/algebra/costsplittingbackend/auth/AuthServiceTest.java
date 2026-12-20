package hr.algebra.costsplittingbackend.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.auth.dto.AuthResponse;
import hr.algebra.costsplittingbackend.auth.dto.LoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.OAuthLoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.UserResponse;
import hr.algebra.costsplittingbackend.auth.login.OAuthCredentials;
import hr.algebra.costsplittingbackend.auth.login.OAuthLoginFlow;
import hr.algebra.costsplittingbackend.auth.login.PasswordLoginFlow;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * UNIT test (Dev 1): AuthService. MOCKAJU se SVI susjedni slojevi (repozitorij, JWT, refresh tokeni,
 * oba toka prijave), pa se provjerava samo logika samog servisa: delegiranje i obnova tokena.
 */
class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final RefreshTokenService refreshTokens = mock(RefreshTokenService.class);
    private final PasswordLoginFlow passwordLogin = mock(PasswordLoginFlow.class);
    private final OAuthLoginFlow oauthLogin = mock(OAuthLoginFlow.class);
    private final AuthService service = new AuthService(users, jwt, refreshTokens, passwordLogin, oauthLogin);

    private static AuthResponse response() {
        return new AuthResponse("access", "refresh", "Bearer", 900, new UserResponse(UUID.randomUUID(), null, null, "Ana"));
    }

    private static User user(UUID id, boolean enabled) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getRole()).thenReturn("USER");
        when(user.isEnabled()).thenReturn(enabled);
        return user;
    }

    @Test
    void login_delegatesToPasswordFlow() {
        LoginRequest request = new LoginRequest("ana@example.com", "Lozinka123");
        AuthResponse expected = response();
        when(passwordLogin.login(request)).thenReturn(expected);

        assertSame(expected, service.login(request));
    }

    @Test
    void loginWithOAuth_buildsCredentialsFromProviderAndRequest() {
        AuthResponse expected = response();
        when(oauthLogin.login(any(OAuthCredentials.class))).thenReturn(expected);

        AuthResponse actual = service.loginWithOAuth(SocialProvider.APPLE, new OAuthLoginRequest("id-token", "Ivo"));

        assertSame(expected, actual);
        ArgumentCaptor<OAuthCredentials> captor = ArgumentCaptor.forClass(OAuthCredentials.class);
        verify(oauthLogin).login(captor.capture());
        assertEquals(SocialProvider.APPLE, captor.getValue().provider());
        assertEquals("id-token", captor.getValue().idToken());
        assertEquals("Ivo", captor.getValue().fullName());
    }

    @Test
    void refresh_rotatesTokenAndIssuesNewAccessToken() {
        UUID id = UUID.randomUUID();
        User u = user(id, true);
        when(refreshTokens.rotate("old")).thenReturn(new RefreshTokenService.Rotated(id, "new-refresh"));
        when(users.findById(id)).thenReturn(Optional.of(u));
        when(jwt.createAccessToken(id, "USER")).thenReturn("new-access");
        when(jwt.accessTtlSeconds()).thenReturn(900L);

        AuthResponse result = service.refresh("old");

        assertEquals("new-access", result.accessToken());
        assertEquals("new-refresh", result.refreshToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(900L, result.expiresIn());
    }


    @Test
    void refresh_rejectsUnknownUser() {
        UUID id = UUID.randomUUID();
        when(refreshTokens.rotate("old")).thenReturn(new RefreshTokenService.Rotated(id, "new"));
        when(users.findById(id)).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class, () -> service.refresh("old"));

        assertEquals("INVALID_CREDENTIALS", e.getCode());
    }

    @Test
    void refresh_rejectsDisabledUser() {
        UUID id = UUID.randomUUID();
        User u = user(id, false);
        when(refreshTokens.rotate("old")).thenReturn(new RefreshTokenService.Rotated(id, "new"));
        when(users.findById(id)).thenReturn(Optional.of(u));

        assertThrows(ApiException.class, () -> service.refresh("old"));
    }


    @Test
    void logout_revokesRefreshToken() {
        service.logout("raw-token");

        verify(refreshTokens).revoke("raw-token");
    }
}
