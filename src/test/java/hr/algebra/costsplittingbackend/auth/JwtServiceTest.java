package hr.algebra.costsplittingbackend.auth;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";
    private final JwtConfig cfg = new JwtConfig();

    private JwtProperties props(String secret, Duration ttl) {
        return new JwtProperties(secret, ttl, Duration.ofDays(30));
    }

    private JwtService service(JwtProperties p) { return new JwtService(p, cfg.jwtEncoder(p)); }
    private JwtDecoder decoder(JwtProperties p) { return cfg.jwtDecoder(p); }

    @Test
    void roundTrip() {
        JwtProperties p = props(SECRET, Duration.ofMinutes(15));
        UUID id = UUID.randomUUID();
        Jwt jwt = decoder(p).decode(service(p).createAccessToken(id, "USER"));
        assertEquals(id.toString(), jwt.getSubject());
        assertEquals("USER", jwt.getClaimAsString("role"));
    }

    @Test
    void rejectsTamperedToken() {
        JwtProperties p = props(SECRET, Duration.ofMinutes(15));
        String token = service(p).createAccessToken(UUID.randomUUID(), "USER");
        String tampered = token.substring(0, token.length() - 3) + "xyz";
        assertThrows(JwtException.class, () -> decoder(p).decode(tampered));
    }

    @Test
    void rejectsExpiredToken() throws InterruptedException {
        JwtProperties p = props(SECRET, Duration.ofSeconds(1));
        String token = service(p).createAccessToken(UUID.randomUUID(), "USER");
        Thread.sleep(1100);
        assertThrows(JwtException.class, () -> decoder(p).decode(token));
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtProperties other = props("another-secret-another-secret-another-1", Duration.ofMinutes(15));
        JwtProperties p = props(SECRET, Duration.ofMinutes(15));
        String token = service(other).createAccessToken(UUID.randomUUID(), "USER");
        assertThrows(JwtException.class, () -> decoder(p).decode(token));
    }

    @Test
    void rejectsShortSecret() {
        assertThrows(IllegalStateException.class, () -> props("short", Duration.ofMinutes(15)));
    }
}