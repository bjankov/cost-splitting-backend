package hr.algebra.costsplittingbackend.auth.verifier;

import java.util.Objects;
import org.springframework.security.oauth2.jwt.Jwt;

/*
 * ======================================================================================
 * OBRAZAC: Adapter (Structural)                                   [Developer 1 - Auth]
 * ======================================================================================
 *
 * PROBLEM
 *   Google i Apple vraćaju ID token kao Spring {@link Jwt} - to je "tuđe" sučelje s
 *   generičkim claimovima (getClaims().get("email_verified")). Pritom se claimovi
 *   razlikuju: Google šalje email_verified kao boolean, Apple kao STRING "true".
 *   Da je to razbacano po servisima, svaki bi morao znati JWT detalje i razlike providera.
 *
 * ZAŠTO BAŠ ADAPTER
 *   Adapter pretvara jedno sučelje (Jwt - Adaptee) u drugo koje klijent očekuje
 *   ({@link IdentityAssertion} - Target), bez mijenjanja Jwt klase koju ne posjedujemo.
 *   Sva "prljava" znanja o claimovima ostaju na JEDNOM mjestu.
 *
 * KAKO RADI (objektni adapter - drži Adaptee kompozicijom)
 *   1. ProviderIdTokenVerifier dekodira i provjeri token -> dobije Jwt.
 *   2. Omota ga:  new JwtIdentityAdapter(jwt)
 *   3. Dalje ga koristi isključivo kroz IdentityAssertion (subject(), email()...).
 *
 * ULOGE:  Target = IdentityAssertion | Adaptee = Jwt | Adapter = ova klasa
 *         Client = ProviderIdTokenVerifier
 */
public final class JwtIdentityAdapter implements IdentityAssertion {

    private final Jwt jwt;

    public JwtIdentityAdapter(Jwt jwt) {
        this.jwt = Objects.requireNonNull(jwt, "jwt");
    }

    @Override
    public String subject() {
        return jwt.getSubject();
    }

    @Override
    public String email() {
        return jwt.getClaimAsString("email");
    }

    @Override
    public boolean emailVerified() {
        Object value = jwt.getClaims().get("email_verified"); // Google: boolean, Apple: "true" (string)
        return value != null && Boolean.parseBoolean(value.toString());
    }

    @Override
    public String name() {
        return jwt.getClaimAsString("name");
    }
}
