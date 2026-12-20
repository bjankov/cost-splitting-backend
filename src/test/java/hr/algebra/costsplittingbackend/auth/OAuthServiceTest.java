package hr.algebra.costsplittingbackend.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialIdentity;
import hr.algebra.costsplittingbackend.user.SocialIdentityRepository;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** UNIT test (Dev 1): OAuthService. Mockaju se verifier tokena i oba repozitorija; provjerava se logika povezivanja računa. */
class OAuthServiceTest {

    private final IdTokenVerifier verifier = mock(IdTokenVerifier.class);
    private final UserRepository users = mock(UserRepository.class);
    private final SocialIdentityRepository identities = mock(SocialIdentityRepository.class);
    private final OAuthService service = new OAuthService(verifier, users, identities);
    private final UUID existingId = UUID.randomUUID();

    @BeforeEach
    void saveReturnsArgument() {
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(identities.findByProviderAndSubject(any(SocialProvider.class), any(String.class))).thenReturn(Optional.empty());
    }

    private void token(String subject, String email, boolean verified, String name) {
        when(verifier.verify(SocialProvider.GOOGLE, "tok")).thenReturn(new VerifiedIdentity(subject, email, verified, name));
    }

    private User saved() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void knownIdentity_returnsLinkedUserWithoutCreatingAnything() {
        token("sub-1", "ana@gmail.com", true, "Ana");
        User linked = mock(User.class);
        when(identities.findByProviderAndSubject(SocialProvider.GOOGLE, "sub-1"))
                .thenReturn(Optional.of(new SocialIdentity(existingId, SocialProvider.GOOGLE, "sub-1")));
        when(users.findById(existingId)).thenReturn(Optional.of(linked));

        assertSame(linked, service.authenticate(SocialProvider.GOOGLE, "tok", null));
        verify(users, never()).save(any(User.class));
        verify(identities, never()).save(any(SocialIdentity.class));
    }

    @Test
    void knownIdentityWithDeletedUser_fails() {
        token("sub-1", "ana@gmail.com", true, "Ana");
        when(identities.findByProviderAndSubject(SocialProvider.GOOGLE, "sub-1"))
                .thenReturn(Optional.of(new SocialIdentity(existingId, SocialProvider.GOOGLE, "sub-1")));
        when(users.findById(existingId)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.authenticate(SocialProvider.GOOGLE, "tok", null));
    }

    @Test
    void newUserWithVerifiedEmail_isCreatedAndLinked() {
        token("sub-1", "  Ana@Gmail.com ", true, "Ana Anić");
        when(users.findByEmail("ana@gmail.com")).thenReturn(Optional.empty());

        service.authenticate(SocialProvider.GOOGLE, "tok", null);

        User created = saved();
        assertEquals("ana@gmail.com", created.getEmail());
        assertEquals("Ana Anić", created.getFullName());
        assertTrue(created.isEmailVerified());
        verify(identities).save(any(SocialIdentity.class));
    }

    @Test
    void existingVerifiedAccountWithSameEmail_isLinkedNotDuplicated() {
        token("sub-1", "ana@gmail.com", true, "Ana");
        User existing = mock(User.class);
        when(existing.isEmailVerified()).thenReturn(true);
        when(existing.getId()).thenReturn(existingId);
        when(users.findByEmail("ana@gmail.com")).thenReturn(Optional.of(existing));

        User result = service.authenticate(SocialProvider.GOOGLE, "tok", null);

        assertSame(existing, result);
        verify(users, never()).save(any(User.class));
        ArgumentCaptor<SocialIdentity> captor = ArgumentCaptor.forClass(SocialIdentity.class);
        verify(identities).save(captor.capture());
        assertEquals(existingId, captor.getValue().getUserId());
    }

    @Test
    void existingUnverifiedAccount_isRejectedToPreventAccountTakeover() {
        token("sub-1", "ana@gmail.com", true, "Ana");
        User existing = mock(User.class);
        when(existing.isEmailVerified()).thenReturn(false);
        when(users.findByEmail("ana@gmail.com")).thenReturn(Optional.of(existing));

        ApiException e = assertThrows(ApiException.class, () -> service.authenticate(SocialProvider.GOOGLE, "tok", null));

        assertEquals("ACCOUNT_EXISTS", e.getCode());
        verify(identities, never()).save(any(SocialIdentity.class));
    }

    @Test
    void unverifiedEmailFromProvider_isIgnoredAndUserHasNoEmail() {
        token("sub-1", "ana@gmail.com", false, null);

        service.authenticate(SocialProvider.GOOGLE, "tok", "Ana iz obrasca");

        User created = saved();
        assertNull(created.getEmail());
        assertEquals("Ana iz obrasca", created.getFullName());
        assertFalse(created.isEmailVerified());
        verify(users, never()).findByEmail(any(String.class));
    }

    @Test
    void displayName_fallsBackToEmailLocalPart() {
        token("sub-1", "marko@gmail.com", true, "   ");
        when(users.findByEmail("marko@gmail.com")).thenReturn(Optional.empty());

        service.authenticate(SocialProvider.GOOGLE, "tok", " ");

        assertEquals("marko", saved().getFullName());
    }

    @Test
    void displayName_fallsBackToGenericNameWithoutEmail() {
        token("sub-1", null, false, null);

        service.authenticate(SocialProvider.GOOGLE, "tok", null);

        assertEquals("Korisnik", saved().getFullName());
    }

    @Test
    void displayName_isTruncatedTo100Characters() {
        token("sub-1", null, false, "x".repeat(150));

        service.authenticate(SocialProvider.GOOGLE, "tok", null);

        assertEquals(100, saved().getFullName().length());
    }
}
