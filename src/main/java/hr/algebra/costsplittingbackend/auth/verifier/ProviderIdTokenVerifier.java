package hr.algebra.costsplittingbackend.auth.verifier;

import hr.algebra.costsplittingbackend.auth.VerifiedIdentity;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.SocialProvider;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/*
 * ======================================================================================
 * OBRAZAC: Factory Method (Creational)                            [Developer 1 - Auth]
 * ======================================================================================
 *
 * PROBLEM
 *   Prijašnji IdTokenVerifier je u konstruktoru ručno gradio dva JwtDecodera (Google,
 *   Apple) i birao ih kroz switch(provider). Dodavanje trećeg providera (npr. Microsoft)
 *   značilo je mijenjanje te klase na tri mjesta: polje, konstruktor i switch.
 *
 * ZAŠTO BAŠ FACTORY METHOD
 *   Algoritam provjere tokena je isti za sve providere (dekodiraj -> provjeri issuer i
 *   audience -> pretvori u identitet), razlikuje se samo KAKO SE GRADI JwtDecoder (drugi
 *   JWKS URL, issuer, audience). Factory Method upravo to izdvaja: nadklasa definira
 *   apstraktnu "tvorničku" metodu {@link #createDecoder()}, a svaka podklasa odlučuje
 *   koji će konkretan proizvod (JwtDecoder) napraviti.
 *
 * KAKO RADI
 *   - {@link #verify(String)} je ZAJEDNIČKI kod: poziva decoder() koji lijeno (jednom)
 *     pozove {@link #createDecoder()}, zatim rezultat omota u {@link JwtIdentityAdapter}.
 *   - GoogleIdTokenVerifier i AppleIdTokenVerifier overrideaju createDecoder().
 *   - Novi provider = nova podklasa (@Component) + vrijednost u enumu SocialProvider.
 *     Nijedna postojeća klasa se ne mijenja (Open/Closed).
 *   - Zašto lijena inicijalizacija: tvornička metoda se NE smije zvati iz konstruktora
 *     nadklase jer polja podklase tada još nisu postavljena.
 *
 * OBRANA (zašto ne samo switch): switch po parametru bi bio dovoljan kad bi se razlikovala samo
 *   vrijednost. Ovdje se razlikuje ono što se STVARA (decoder s drugim JWKS-om, issuerom i
 *   audienceom), a novi provider ne smije tražiti izmjenu postojećih klasa. Ako bi se razlika
 *   ikad svela na konstante, dovoljna bi bila konfiguracija i obrazac bi se mogao ukloniti.
 *
 * ULOGE:  Creator = ova klasa | ConcreteCreator = Google/AppleIdTokenVerifier
 *         Product = JwtDecoder
 */
public abstract class ProviderIdTokenVerifier {

    private volatile JwtDecoder decoder;

    /** Za koji provider je ovaj verifier zadužen. */
    public abstract SocialProvider provider();

    /** FACTORY METHOD: svaka podklasa gradi decoder za svog providera. */
    protected abstract JwtDecoder createDecoder();

    public final VerifiedIdentity verify(String idToken) {
        try {
            Jwt jwt = decoder().decode(idToken);
            IdentityAssertion identity = new JwtIdentityAdapter(jwt); // Adapter (Developer 1)
            return new VerifiedIdentity(identity.subject(), identity.email(),
                    identity.emailVerified(), identity.name());
        } catch (JwtException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_ID_TOKEN", "Neispravan ID token.");
        }
    }

    private JwtDecoder decoder() {
        JwtDecoder local = decoder;
        if (local == null) {
            synchronized (this) {
                local = decoder;
                if (local == null) {
                    local = createDecoder();
                    decoder = local;
                }
            }
        }
        return local;
    }

    /** Zajednička gradnja decodera (RS256 + provjera vremena, issuera i audiencea). */
    protected static JwtDecoder buildDecoder(String jwksUri, Set<String> issuers, Set<String> audiences) {
        return withValidators(NimbusJwtDecoder.withJwkSetUri(jwksUri).build(), issuers, audiences);
    }

    /**
     * Dodaje provjere (vrijeme, issuer, audience) na zadani decoder. Izdvojeno iz buildDecoder() da se
     * validacija može testirati bez mreže: test preda decoder s lokalnim ključem umjesto Googleova JWKS-a.
     */
    protected static JwtDecoder withValidators(NimbusJwtDecoder nimbus, Set<String> issuers, Set<String> audiences) {
        OAuth2TokenValidator<Jwt> issuerValidator = jwt -> {
            String iss = jwt.getClaimAsString("iss");
            return iss != null && issuers.contains(iss) ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Neispravan issuer.", null));
        };
        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> {
            List<String> aud = jwt.getAudience();
            return aud != null && aud.stream().anyMatch(audiences::contains) ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Neispravan audience.", null));
        };
        nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(), issuerValidator, audienceValidator));
        return nimbus;
    }
}
