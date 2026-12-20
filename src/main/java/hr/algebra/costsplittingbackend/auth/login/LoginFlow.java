package hr.algebra.costsplittingbackend.auth.login;

import hr.algebra.costsplittingbackend.auth.JwtService;
import hr.algebra.costsplittingbackend.auth.RefreshTokenService;
import hr.algebra.costsplittingbackend.auth.dto.AuthResponse;
import hr.algebra.costsplittingbackend.auth.dto.UserResponse;
import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.user.User;
import org.springframework.http.HttpStatus;

/*
 * ======================================================================================
 * OBRAZAC: Template Method (Behavioral)                           [Developer 1 - Auth]
 * ======================================================================================
 *
 * PROBLEM
 *   Prijava lozinkom i prijava preko Googlea/Applea imaju ISTI kostur:
 *       1. utvrdi tko je korisnik          (RAZLIKUJE SE)
 *       2. provjeri je li račun aktivan    (isto)
 *       3. izdaj access + refresh token    (isto)
 *   U AuthService su koraci 2 i 3 bili napisani dvaput (u login() i loginWithOAuth()).
 *   Sigurnosno pravilo "onemogućen korisnik se ne može prijaviti" bilo je na dva mjesta,
 *   pa bi se lako dogodilo da se promijeni samo jedno (npr. kad se doda treći način prijave).
 *
 * ZAŠTO BAŠ TEMPLATE METHOD
 *   Kostur algoritma je fiksan u nadklasi, a podklase mijenjaju samo korak koji se razlikuje.
 *   Metoda login() je final: podklasa NE MOŽE preskočiti provjeru aktivnog računa ni
 *   promijeniti redoslijed koraka, što je u ovom slučaju sigurnosno svojstvo, a ne samo
 *   ušteda koda. (Strategy bi mijenjao cijeli algoritam kompozicijom; ovdje se mijenja
 *   samo jedan korak, a ostalo mora ostati nepromijenjeno, pa je nasljeđivanje ispravan alat.)
 *
 * KAKO RADI
 *   login(credentials)                      <- TEMPLATE METHOD (final, kostur)
 *      user = authenticate(credentials)     <- apstraktni korak; podklasa ga implementira
 *      if (!user.isEnabled()) -> 401        <- zajednički korak
 *      izdaj tokene i složi AuthResponse    <- zajednički korak
 *
 *   PasswordLoginFlow: authenticate = pronađi po emailu/telefonu + provjeri lozinku
 *   OAuthLoginFlow:    authenticate = provjeri ID token providera + pronađi/kreiraj korisnika
 *   Novi način prijave (npr. magic link) = nova podklasa s jednom metodom.
 *
 * Napomena: ponašanje je isto kao prije (iste greške, isti statusi), pa postojeći
 * AuthFlowTest i OAuthLoginTest prolaze bez izmjena.
 *
 * ULOGE:  AbstractClass = ova klasa | templateMethod = login()
 *         primitive operation = authenticate() | ConcreteClass = Password/OAuthLoginFlow
 *         Client = AuthService
 */
public abstract class LoginFlow<C> {

    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;

    protected LoginFlow(JwtService jwt, RefreshTokenService refreshTokens) {
        this.jwt = jwt;
        this.refreshTokens = refreshTokens;
    }

    /** TEMPLATE METHOD: fiksan kostur prijave, podklase ga ne mogu nadjačati. */
    public final AuthResponse login(C credentials) {
        User user = authenticate(credentials);
        if (!user.isEnabled()) {
            throw invalidCredentials();
        }
        String refreshToken = refreshTokens.issue(user.getId());
        return new AuthResponse(jwt.createAccessToken(user.getId(), user.getRole()), refreshToken,
                "Bearer", jwt.accessTtlSeconds(), UserResponse.from(user));
    }

    /**
     * Jedini korak koji se razlikuje po načinu prijave.
     *
     * @return korisnik čiji su podaci ispravni
     * @throws ApiException 401 {@link #invalidCredentials()} ako autentikacija ne uspije
     */
    protected abstract User authenticate(C credentials);

    /** Jedna zajednička poruka za sve neuspjehe prijave, da se ne otkriva što je točno pogrešno. */
    public static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Neispravni podaci za prijavu.");
    }
}
