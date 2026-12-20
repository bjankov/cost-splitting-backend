package hr.algebra.costsplittingbackend.auth.login;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.auth.JwtService;
import hr.algebra.costsplittingbackend.auth.OAuthService;
import hr.algebra.costsplittingbackend.auth.RefreshTokenService;
import hr.algebra.costsplittingbackend.auth.dto.AuthResponse;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import hr.algebra.costsplittingbackend.user.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** UNIT test (Dev 1): OAuthLoginFlow. OAuthService, JwtService i RefreshTokenService su mockovi. */
class OAuthLoginFlowTest {

    private final JwtService jwt = mock(JwtService.class);
    private final RefreshTokenService refreshTokens = mock(RefreshTokenService.class);
    private final OAuthService oauth = mock(OAuthService.class);
    private final OAuthLoginFlow flow = new OAuthLoginFlow(jwt, refreshTokens, oauth);

    @Test
    void authenticatesThroughOAuthServiceThenIssuesTokens() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getRole()).thenReturn("USER");
        when(user.isEnabled()).thenReturn(true);
        when(oauth.authenticate(SocialProvider.GOOGLE, "id-token", "Ana")).thenReturn(user);
        when(refreshTokens.issue(id)).thenReturn("refresh");
        when(jwt.createAccessToken(id, "USER")).thenReturn("access");

        AuthResponse response = flow.login(new OAuthCredentials(SocialProvider.GOOGLE, "id-token", "Ana"));

        assertEquals("access", response.accessToken());
        assertEquals("refresh", response.refreshToken());
    }
}
