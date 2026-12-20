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
import hr.algebra.costsplittingbackend.auth.dto.LoginRequest;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

/** UNIT test (Dev 1): PasswordLoginFlow (konkretna klasa obrasca Template Method). Svi susjedi su mockovi. */
class PasswordLoginFlowTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final JwtService jwt = mock(JwtService.class);
    private final RefreshTokenService refreshTokens = mock(RefreshTokenService.class);
    private PasswordLoginFlow flow;
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        when(encoder.encode(any(CharSequence.class))).thenReturn("DUMMY");
        flow = new PasswordLoginFlow(jwt, refreshTokens, users, encoder);
        when(jwt.createAccessToken(any(UUID.class), any(String.class))).thenReturn("access");
        when(refreshTokens.issue(any(UUID.class))).thenReturn("refresh");
    }

    private User user(String hash) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getRole()).thenReturn("USER");
        when(user.isEnabled()).thenReturn(true);
        when(user.getPasswordHash()).thenReturn(hash);
        return user;
    }

    private static void assertInvalid(Runnable action) {
        assertEquals("INVALID_CREDENTIALS", assertThrows(ApiException.class, action::run).getCode());
    }

    @Test
    void emailLogin_succeedsWithCorrectPassword() {
        User u = user("HASH");
        when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(u));
        when(encoder.matches("Lozinka123", "HASH")).thenReturn(true);

        AuthResponse response = flow.login(new LoginRequest("  Ana@Example.com ", "Lozinka123"));

        assertEquals("access", response.accessToken());
        assertEquals("refresh", response.refreshToken());
    }

    @Test
    void phoneLogin_normalizesNumberBeforeLookup() {
        User u = user("HASH");
        when(users.findByPhone("+385912345678")).thenReturn(Optional.of(u));
        when(encoder.matches("Lozinka123", "HASH")).thenReturn(true);

        assertEquals("access", flow.login(new LoginRequest("+385 91 234 5678", "Lozinka123")).accessToken());
    }


    @Test
    void unknownUser_isRejectedButPasswordIsStillComparedAgainstDummyHash() {
        when(users.findByEmail("nitko@example.com")).thenReturn(Optional.empty());

        assertInvalid(() -> flow.login(new LoginRequest("nitko@example.com", "Lozinka123")));

        verify(encoder).matches("Lozinka123", "DUMMY"); // isto trajanje kao za postojećeg korisnika
    }

    @Test
    void wrongPassword_isRejected() {
        User u = user("HASH");
        when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(u));
        when(encoder.matches("kriva", "HASH")).thenReturn(false);

        assertInvalid(() -> flow.login(new LoginRequest("ana@example.com", "kriva")));
        verify(refreshTokens, never()).issue(any(UUID.class));
    }

    @Test
    void socialOnlyAccount_withoutPasswordCannotLogInWithPassword() {
        User u = user(null);
        when(users.findByEmail("ana@example.com")).thenReturn(Optional.of(u));
        when(encoder.matches(any(CharSequence.class), any(String.class))).thenReturn(true);

        assertInvalid(() -> flow.login(new LoginRequest("ana@example.com", "bilo-što")));
    }


    @Test
    void malformedPhoneIdentifier_isTreatedAsUnknownUser() {
        assertInvalid(() -> flow.login(new LoginRequest("12345", "Lozinka123")));

        verify(users, never()).findByPhone(any(String.class));
    }
}
