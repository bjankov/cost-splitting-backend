package hr.algebra.costsplittingbackend.auth.login;

import hr.algebra.costsplittingbackend.user.SocialProvider;

/*
 * Ulaz za {@link OAuthLoginFlow} (Developer 1): koji provider, njegov ID token i neobavezno
 * ime koje je klijent poslao (Apple ga šalje samo pri prvoj prijavi). Zasebni record jer
 * Template Method prima JEDAN objekt vjerodajnica, a provider dolazi iz URL-a, ne iz tijela zahtjeva.
 */
public record OAuthCredentials(SocialProvider provider, String idToken, String fullName) {}
