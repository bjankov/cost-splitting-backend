package hr.algebra.costsplittingbackend.user;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import hr.algebra.costsplittingbackend.auth.RefreshToken;
import hr.algebra.costsplittingbackend.auth.RefreshTokenRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** INTEGRACIJSKI test (Dev 1): UserRepository, SocialIdentityRepository i RefreshTokenRepository nad pravom bazom, bez mockova. */
class UserRepositoriesIntegrationTest extends AbstractIntegrationTest {

    @Autowired private UserRepository users;
    @Autowired private SocialIdentityRepository identities;
    @Autowired private RefreshTokenRepository refreshTokens;

    @Test
    void userLookupsByEmailAndPhone() {
        User saved = users.save(User.withPassword("ana@example.com", "+385912345678", "HASH", "Ana"));

        assertNotNull(saved.getId());
        assertTrue(users.existsByEmail("ana@example.com"));
        assertTrue(users.existsByPhone("+385912345678"));
        assertFalse(users.existsByEmail("drugi@example.com"));
        assertEquals(saved.getId(), users.findByEmail("ana@example.com").orElseThrow().getId());
        assertEquals("Ana", users.findByPhone("+385912345678").orElseThrow().getFullName());
        assertTrue(users.findByEmail("nitko@example.com").isEmpty());
    }

    @Test
    void socialIdentityIsFoundByProviderAndSubject() {
        UUID userId = users.save(User.fromSocial("ana@gmail.com", "Ana")).getId();
        identities.save(new SocialIdentity(userId, SocialProvider.GOOGLE, "sub-1"));

        assertEquals(userId, identities.findByProviderAndSubject(SocialProvider.GOOGLE, "sub-1").orElseThrow().getUserId());
        assertTrue(identities.findByProviderAndSubject(SocialProvider.APPLE, "sub-1").isEmpty());
        assertTrue(identities.findByProviderAndSubject(SocialProvider.GOOGLE, "drugi").isEmpty());
    }

    @Test
    void refreshTokenLookupAndRevokeAllForUser() {
        UUID userId = users.save(User.withPassword("ana@example.com", null, "HASH", "Ana")).getId();
        refreshTokens.save(new RefreshToken(userId, "hash-1", Instant.now().plusSeconds(600)));
        refreshTokens.save(new RefreshToken(userId, "hash-2", Instant.now().plusSeconds(600)));

        assertFalse(refreshTokens.findByTokenHashForUpdate("hash-1").orElseThrow().isRevoked());
        assertEquals(2, refreshTokens.revokeAllByUserId(userId));
        assertTrue(refreshTokens.findByTokenHashForUpdate("hash-1").orElseThrow().isRevoked());
        assertEquals(0, refreshTokens.revokeAllByUserId(userId));
        assertTrue(refreshTokens.findByTokenHashForUpdate("nepoznat").isEmpty());
    }
}
