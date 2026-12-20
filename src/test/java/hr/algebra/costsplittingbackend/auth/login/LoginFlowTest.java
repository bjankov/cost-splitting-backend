package hr.algebra.costsplittingbackend.auth.login;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.auth.JwtService;
import hr.algebra.costsplittingbackend.auth.RefreshTokenService;
import hr.algebra.costsplittingbackend.auth.dto.AuthResponse;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.User;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Template Method (Developer 1): kostur je zajednički za sve načine prijave, a podklasa
 * daje samo korak authenticate(). Koristi Mockito (dolazi sa spring-boot-starter-test).
 */
class LoginFlowTest {

    private final JwtService jwt = mock(JwtService.class);
    private final RefreshTokenService refreshTokens = mock(RefreshTokenService.class);

    private LoginFlow<String> flowReturning(User user) {
        return new LoginFlow<>(jwt, refreshTokens) {
            @Override protected User authenticate(String credentials) { return user; }
        };
    }

    private User user(boolean enabled) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(UUID.randomUUID());
        when(user.getRole()).thenReturn("USER");
        when(user.isEnabled()).thenReturn(enabled);
        return user;
    }

    @Test
    void enabledUser_getsTokensIssuedByCommonSteps() {
        when(refreshTokens.issue(any())).thenReturn("refresh-1");
        when(jwt.createAccessToken(any(), any())).thenReturn("access-1");
        when(jwt.accessTtlSeconds()).thenReturn(900L);

        AuthResponse response = flowReturning(user(true)).login("bilo-koje");

        assertEquals("access-1", response.accessToken());
        assertEquals("refresh-1", response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());
    }

    @Test
    void disabledUser_isRejectedBySkeleton_andNoTokenIsIssued() {
        ApiException e = assertThrows(ApiException.class, () -> flowReturning(user(false)).login("x"));

        assertEquals("INVALID_CREDENTIALS", e.getCode());
        verify(refreshTokens, never()).issue(any());
    }

    @Test
    void failedAuthenticateStepStopsTheTemplate() {
        LoginFlow<String> failing = new LoginFlow<>(jwt, refreshTokens) {
            @Override protected User authenticate(String credentials) { throw invalidCredentials(); }
        };

        assertThrows(ApiException.class, () -> failing.login("x"));
        verify(refreshTokens, never()).issue(any());
    }
}
