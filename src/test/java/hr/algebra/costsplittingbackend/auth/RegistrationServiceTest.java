package hr.algebra.costsplittingbackend.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.auth.dto.RegisterRequest;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

/** UNIT test (Dev 1): RegistrationService. Repozitorij i enkoder lozinke su mockovi. */
class RegistrationServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final RegistrationService service = new RegistrationService(users, encoder);

    @BeforeEach
    void stubs() {
        when(encoder.encode("Lozinka123")).thenReturn("HASH");
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static RegisterRequest request(String email, String phone) {
        return new RegisterRequest(email, phone, "Lozinka123", "  Ana Anić ");
    }

    @Test
    void registersWithEmail_normalizesAndHashesPassword() {
        User user = service.register(request("  ANA@Example.com ", null));

        assertEquals("ana@example.com", user.getEmail());
        assertNull(user.getPhone());
        assertEquals("HASH", user.getPasswordHash());
        assertEquals("Ana Anić", user.getFullName());
    }

    @Test
    void registersWithPhoneOnly_stripsSeparators() {
        User user = service.register(request(null, "+385 (91) 234-5678"));

        assertEquals("+385912345678", user.getPhone());
        assertNull(user.getEmail());
    }

    @Test
    void requiresEmailOrPhone() {
        ApiException e = assertThrows(ApiException.class, () -> service.register(request("  ", " ")));

        assertEquals("CONTACT_REQUIRED", e.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
        verify(users, never()).save(any(User.class));
    }

    @Test
    void rejectsTakenEmail() {
        when(users.existsByEmail("ana@example.com")).thenReturn(true);

        ApiException e = assertThrows(ApiException.class, () -> service.register(request("ana@example.com", null)));

        assertEquals("EMAIL_TAKEN", e.getCode());
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
    }

    @Test
    void rejectsTakenPhone() {
        when(users.existsByPhone("+385912345678")).thenReturn(true);

        ApiException e = assertThrows(ApiException.class, () -> service.register(request(null, "+385912345678")));

        assertEquals("PHONE_TAKEN", e.getCode());
    }

    @Test
    void rejectsInvalidPhoneFormat() {
        ApiException e = assertThrows(ApiException.class, () -> service.register(request(null, "0912345678")));

        assertEquals("INVALID_PHONE", e.getCode());
    }
}
