package hr.algebra.costsplittingbackend.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.auth.dto.AuthResponse;
import hr.algebra.costsplittingbackend.auth.dto.LoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.OAuthLoginRequest;
import hr.algebra.costsplittingbackend.auth.dto.RefreshRequest;
import hr.algebra.costsplittingbackend.auth.dto.RegisterRequest;
import hr.algebra.costsplittingbackend.auth.dto.UserResponse;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

/** UNIT test (Dev 1): AuthController. Mockaju se servisi i repozitorij; provjerava se samo HTTP sloj (statusi i delegiranje). */
class AuthControllerTest {

    private final RegistrationService registration = mock(RegistrationService.class);
    private final AuthService auth = mock(AuthService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AuthController controller = new AuthController(registration, auth, users);
    private final AuthResponse tokens = new AuthResponse("a", "r", "Bearer", 900, new UserResponse(UUID.randomUUID(), null, null, "Ana"));

    @Test
    void register_returns201WithUserBody() {
        User created = User.withPassword("ana@example.com", null, "hash", "Ana");
        RegisterRequest request = new RegisterRequest("ana@example.com", null, "Lozinka123", "Ana");
        when(registration.register(request)).thenReturn(created);

        ResponseEntity<UserResponse> response = controller.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("ana@example.com", response.getBody().email());
        assertEquals("Ana", response.getBody().fullName());
    }

    @Test
    void login_delegatesToService() {
        LoginRequest request = new LoginRequest("ana@example.com", "Lozinka123");
        when(auth.login(request)).thenReturn(tokens);

        assertSame(tokens, controller.login(request));
    }

    @Test
    void refresh_passesRawTokenToService() {
        when(auth.refresh("raw")).thenReturn(tokens);

        assertSame(tokens, controller.refresh(new RefreshRequest("raw")));
    }

    @Test
    void logout_revokesToken() {
        controller.logout(new RefreshRequest("raw"));

        verify(auth).logout("raw");
    }

    @Test
    void google_and_apple_useTheirProvider() {
        OAuthLoginRequest request = new OAuthLoginRequest("token", "Ivo");
        when(auth.loginWithOAuth(any(SocialProvider.class), any(OAuthLoginRequest.class))).thenReturn(tokens);

        assertSame(tokens, controller.google(request));
        assertSame(tokens, controller.apple(request));

        verify(auth).loginWithOAuth(SocialProvider.GOOGLE, request);
        verify(auth).loginWithOAuth(SocialProvider.APPLE, request);
    }

    @Test
    void me_returnsCurrentUser() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getFullName()).thenReturn("Ana");
        when(users.findById(id)).thenReturn(Optional.of(user));

        UserResponse me = controller.me(jwtFor(id));

        assertEquals(id, me.id());
        assertEquals("Ana", me.fullName());
    }

    @Test
    void me_unknownUserIs401() {
        UUID id = UUID.randomUUID();
        when(users.findById(id)).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class, () -> controller.me(jwtFor(id)));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getStatus());
        assertEquals("UNAUTHORIZED", e.getCode());
    }

    private static Jwt jwtFor(UUID id) {
        return Jwt.withTokenValue("token").header("alg", "HS256").subject(id.toString()).build();
    }
}
