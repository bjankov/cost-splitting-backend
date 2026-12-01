package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.common.IdentifierNormalizer;
import hr.algebra.costsplittingbackend.user.SocialIdentity;
import hr.algebra.costsplittingbackend.user.SocialIdentityRepository;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OAuthService {

    private final IdTokenVerifier verifier;
    private final UserRepository users;
    private final SocialIdentityRepository identities;

    public OAuthService(IdTokenVerifier verifier, UserRepository users, SocialIdentityRepository identities) {
        this.verifier = verifier;
        this.users = users;
        this.identities = identities;
    }

    @Transactional
    public User authenticate(SocialProvider provider, String idToken, String fullNameHint) {
        VerifiedIdentity id = verifier.verify(provider, idToken);
        return identities.findByProviderAndSubject(provider, id.subject())
                .map(i -> users.findById(i.getUserId()).orElseThrow())
                .orElseGet(() -> createOrLink(provider, id, fullNameHint));
    }

    private User createOrLink(SocialProvider provider, VerifiedIdentity id, String fullNameHint) {
        String email = id.emailVerified() ? IdentifierNormalizer.email(id.email()) : null;
        User user;

        if (email != null) {
            Optional<User> existing = users.findByEmail(email);
            if (existing.isPresent()) {
                user = existing.get();
                // Zaštita od pre-hijackinga: ne povezujemo na račun čiji email nikad nije potvrđen.
                if (!user.isEmailVerified()) {
                    throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_EXISTS",
                            "Račun s ovim emailom već postoji. Prijavite se lozinkom.");
                }
            } else {
                user = users.save(User.fromSocial(email, displayName(id, fullNameHint, email)));
            }
        } else {
            user = users.save(User.fromSocial(null, displayName(id, fullNameHint, null)));
        }

        identities.save(new SocialIdentity(user.getId(), provider, id.subject()));
        return user;
    }

    private static String displayName(VerifiedIdentity id, String hint, String email) {
        for (String candidate : new String[]{id.name(), hint}) {
            if (candidate != null && !candidate.isBlank()) {
                String c = candidate.trim();
                return c.length() > 100 ? c.substring(0, 100) : c;
            }
        }
        return email != null ? email.substring(0, email.indexOf('@')) : "Korisnik";
    }
}