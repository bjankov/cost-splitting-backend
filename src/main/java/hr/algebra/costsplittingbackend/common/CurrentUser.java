package hr.algebra.costsplittingbackend.common;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/*
 * Pomoćna klasa (nije design pattern): jedno mjesto za čitanje ID-a prijavljenog korisnika
 * iz JWT-a. Postojeći AuthController to radi inline (UUID.fromString(jwt.getSubject()));
 * novi controlleri (grupe, troškovi, salda, obavijesti) koriste ovo da se ne ponavlja
 * isti kod u svakom.
 *
 * "subject" JWT-a postavlja JwtService.createAccessToken(userId, role).
 */
public final class CurrentUser {

    private CurrentUser() {}

    public static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
