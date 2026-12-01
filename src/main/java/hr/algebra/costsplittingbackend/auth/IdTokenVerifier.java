package hr.algebra.costsplittingbackend.auth;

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
import org.springframework.stereotype.Component;

@Component
public class IdTokenVerifier {

    private static final String GOOGLE_JWKS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final String APPLE_JWKS = "https://appleid.apple.com/auth/keys";

    private final JwtDecoder google;
    private final JwtDecoder apple;

    public IdTokenVerifier(OAuthProperties props) {
        this.google = decoder(GOOGLE_JWKS,
                Set.of("https://accounts.google.com", "accounts.google.com"),
                Set.copyOf(props.google().clientIds()));
        this.apple = decoder(APPLE_JWKS,
                Set.of("https://appleid.apple.com"),
                Set.of(props.apple().clientId()));
    }

    public VerifiedIdentity verify(SocialProvider provider, String idToken) {
        JwtDecoder decoder = switch (provider) {
            case GOOGLE -> google;
            case APPLE -> apple;
        };
        try {
            Jwt jwt = decoder.decode(idToken);
            Object ev = jwt.getClaims().get("email_verified"); // Google: boolean, Apple: "true" ili boolean
            boolean emailVerified = ev != null && Boolean.parseBoolean(ev.toString());
            return new VerifiedIdentity(jwt.getSubject(), jwt.getClaimAsString("email"),
                    emailVerified, jwt.getClaimAsString("name"));
        } catch (JwtException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_ID_TOKEN", "Neispravan ID token.");
        }
    }

    private static JwtDecoder decoder(String jwksUri, Set<String> issuers, Set<String> audiences) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwksUri).build(); // RS256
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
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(), issuerValidator, audienceValidator));
        return decoder;
    }
}