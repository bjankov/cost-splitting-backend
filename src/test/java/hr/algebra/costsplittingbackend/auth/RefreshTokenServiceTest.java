package hr.algebra.costsplittingbackend.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.common.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** UNIT test (Dev 1): RefreshTokenService. Repozitorij je mock; provjerava se hashiranje, rotacija i detekcija ponovne uporabe. */
class RefreshTokenServiceTest {

    private final RefreshTokenRepository repo = mock(RefreshTokenRepository.class);
    private final JwtProperties props = new JwtProperties("unit-test-secret-unit-test-secret-1234", Duration.ofMinutes(15), Duration.ofDays(30));
    private final RefreshTokenService service = new RefreshTokenService(repo, props);
    private final UUID userId = UUID.randomUUID();

    private RefreshToken tokenFor(String raw, Instant expiresAt) {
        return new RefreshToken(userId, RefreshTokenService.hash(raw), expiresAt);
    }

    @Test
    void issue_returnsRandomRawTokenAndStoresOnlyItsHash() {
        String first = service.issue(userId);
        String second = service.issue(userId);

        assertTrue(first.length() >= 43);                     // 32 bajta u Base64 bez padinga
        assertNotEquals(first, second);                       // svaki put drukčiji
        verify(repo, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void issue_storedTokenExpiresAfterConfiguredTtl() {
        service.issue(userId);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repo).save(captor.capture());
        assertEquals(userId, captor.getValue().getUserId());
        assertFalse(captor.getValue().isRevoked());
        assertTrue(captor.getValue().getExpiresAt().isAfter(Instant.now().plus(Duration.ofDays(29))));
    }

    @Test
    void rotate_revokesOldTokenAndIssuesNewOne() {
        RefreshToken stored = tokenFor("raw", Instant.now().plus(Duration.ofDays(1)));
        when(repo.findByTokenHashForUpdate(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(stored));

        RefreshTokenService.Rotated rotated = service.rotate("raw");

        assertEquals(userId, rotated.userId());
        assertNotEquals("raw", rotated.refreshToken());
        assertTrue(stored.isRevoked());
        verify(repo).save(stored);
    }

    @Test
    void rotate_unknownTokenIsRejected() {
        when(repo.findByTokenHashForUpdate(any(String.class))).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class, () -> service.rotate("nepoznat"));

        assertEquals("INVALID_REFRESH_TOKEN", e.getCode());
    }

    @Test
    void rotate_reusedTokenRevokesEveryTokenOfTheUser() {
        RefreshToken stored = tokenFor("raw", Instant.now().plus(Duration.ofDays(1)));
        stored.revoke();
        when(repo.findByTokenHashForUpdate(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(stored));

        assertThrows(ApiException.class, () -> service.rotate("raw"));

        verify(repo).revokeAllByUserId(userId);
    }

    @Test
    void rotate_expiredTokenIsRejectedWithoutRevokingOthers() {
        RefreshToken stored = tokenFor("raw", Instant.now().minusSeconds(60));
        when(repo.findByTokenHashForUpdate(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(stored));

        assertThrows(ApiException.class, () -> service.rotate("raw"));

        verify(repo, never()).revokeAllByUserId(any(UUID.class));
        assertFalse(stored.isRevoked());
    }

    @Test
    void revoke_marksExistingTokenRevoked() {
        RefreshToken stored = tokenFor("raw", Instant.now().plus(Duration.ofDays(1)));
        when(repo.findByTokenHashForUpdate(RefreshTokenService.hash("raw"))).thenReturn(Optional.of(stored));

        service.revoke("raw");

        assertTrue(stored.isRevoked());
        verify(repo).save(stored);
    }

    @Test
    void revoke_unknownTokenIsSilentlyIgnored() {
        when(repo.findByTokenHashForUpdate(any(String.class))).thenReturn(Optional.empty());

        service.revoke("nepoznat");

        verify(repo, never()).save(any(RefreshToken.class));
    }

    @Test
    void hash_isDeterministicSha256Hex() {
        assertEquals(RefreshTokenService.hash("abc"), RefreshTokenService.hash("abc"));
        assertEquals(64, RefreshTokenService.hash("abc").length());
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", RefreshTokenService.hash("abc"));
    }
}
