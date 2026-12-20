package hr.algebra.costsplittingbackend.user;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.auth.RefreshToken;
import hr.algebra.costsplittingbackend.auth.dto.UserResponse;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** UNIT test (Dev 1): entiteti User, SocialIdentity, RefreshToken i DTO UserResponse (statičke tvornice i dohvatnici). */
class UserAndIdentityTest {

    @Test
    void withPassword_createsEnabledUnverifiedUserWithRole() {
        User user = User.withPassword("ana@example.com", "+385912345678", "HASH", "Ana");

        assertEquals("ana@example.com", user.getEmail());
        assertEquals("+385912345678", user.getPhone());
        assertEquals("HASH", user.getPasswordHash());
        assertEquals("Ana", user.getFullName());
        assertEquals("USER", user.getRole());
        assertTrue(user.isEnabled());
        assertFalse(user.isEmailVerified());
        assertNull(user.getId());
    }

    @Test
    void fromSocial_withEmailIsVerifiedAndHasNoPassword() {
        User user = User.fromSocial("ana@gmail.com", "Ana");

        assertTrue(user.isEmailVerified());
        assertNull(user.getPasswordHash());
        assertNull(user.getPhone());
    }

    @Test
    void fromSocial_withoutEmailIsNotVerified() {
        assertFalse(User.fromSocial(null, "Ana").isEmailVerified());
    }

    @Test
    void userResponse_exposesOnlyPublicFields() {
        UserResponse response = UserResponse.from(User.withPassword("a@b.hr", null, "HASH", "Ana"));

        assertEquals("a@b.hr", response.email());
        assertEquals("Ana", response.fullName());
        assertNull(response.phone());
    }

    @Test
    void socialIdentity_remembersUser() {
        UUID id = UUID.randomUUID();

        assertEquals(id, new SocialIdentity(id, SocialProvider.GOOGLE, "sub").getUserId());
    }

    @Test
    void refreshToken_startsActiveAndCanBeRevoked() {
        Instant expires = Instant.now().plusSeconds(60);
        RefreshToken token = new RefreshToken(UUID.randomUUID(), "hash", expires);

        assertFalse(token.isRevoked());
        assertEquals(expires, token.getExpiresAt());
        token.revoke();
        assertTrue(token.isRevoked());
    }
}
