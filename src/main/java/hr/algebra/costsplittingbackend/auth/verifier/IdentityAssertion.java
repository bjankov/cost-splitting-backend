package hr.algebra.costsplittingbackend.auth.verifier;

/*
 * ======================================================================================
 * OBRAZAC: Adapter (Structural)  --  CILJNO SUČELJE (Target)      [Developer 1 - Auth]
 * ======================================================================================
 *
 * ULOGA U OBRASCU: "Target" = sučelje koje NAŠA aplikacija očekuje, neovisno o tome tko
 * je izdao token. Naš kod želi pitati samo: tko je korisnik, koji je email, je li potvrđen.
 *
 * Vidi {@link JwtIdentityAdapter} za cijelo objašnjenje problema i rješenja.
 */
public interface IdentityAssertion {

    String subject();

    String email();

    /** Je li provider potvrdio vlasništvo nad emailom (ključno za zaštitu od pre-hijackinga). */
    boolean emailVerified();

    String name();
}
