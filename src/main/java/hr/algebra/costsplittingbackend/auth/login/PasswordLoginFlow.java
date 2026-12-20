package hr.algebra.costsplittingbackend.auth.login;

import hr.algebra.costsplittingbackend.auth.JwtService;
import hr.algebra.costsplittingbackend.auth.RefreshTokenService;
import hr.algebra.costsplittingbackend.auth.dto.LoginRequest;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.common.IdentifierNormalizer;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Template Method - ConcreteClass "lozinka"             [Developer 1 - Auth]
 *
 * Implementira samo korak authenticate(): pronađi korisnika po emailu ili telefonu i provjeri
 * lozinku. Kod je preseljen iz AuthService.login() bez promjene ponašanja.
 *
 * Zaštita od mjerenja vremena (timing attack): lozinka se UVIJEK uspoređuje s hashom, čak i
 * kad korisnik ne postoji (tada s dummyHash), da odgovor ne otkriva postoji li račun.
 * Vidi {@link LoginFlow}.
 */
@Component
public class PasswordLoginFlow extends LoginFlow<LoginRequest> {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String dummyHash;

    public PasswordLoginFlow(JwtService jwt, RefreshTokenService refreshTokens,
                             UserRepository users, PasswordEncoder encoder) {
        super(jwt, refreshTokens);
        this.users = users;
        this.encoder = encoder;
        this.dummyHash = encoder.encode("dummy-password-for-timing");
    }

    @Override
    protected User authenticate(LoginRequest req) {
        User user = findByIdentifier(req.identifier());
        boolean hasPassword = user != null && user.getPasswordHash() != null;
        boolean matches = encoder.matches(req.password(), hasPassword ? user.getPasswordHash() : dummyHash);
        if (!hasPassword || !matches) {
            throw invalidCredentials();
        }
        return user;
    }

    private User findByIdentifier(String identifier) {
        try {
            String id = identifier.trim();
            return (id.contains("@")
                    ? users.findByEmail(IdentifierNormalizer.email(id))
                    : users.findByPhone(IdentifierNormalizer.phone(id))).orElse(null);
        } catch (ApiException invalidPhoneFormat) {
            return null;
        }
    }
}
