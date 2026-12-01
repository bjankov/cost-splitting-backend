package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    public record Rotated(UUID userId, String refreshToken) {}

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repo;
    private final JwtProperties props;

    public RefreshTokenService(RefreshTokenRepository repo, JwtProperties props) {
        this.repo = repo;
        this.props = props;
    }

    @Transactional
    public String issue(UUID userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repo.save(new RefreshToken(userId, hash(raw), Instant.now().plus(props.refreshTtl())));
        return raw;
    }

    /**
     * Rotacija: stari token se poništava, izdaje se novi. Ako se pokuša ponovno iskoristiti
     * već poništen token (moguća krađa), poništavaju se SVI tokeni korisnika.
     * noRollbackFor osigurava da se to poništavanje commita iako bacamo iznimku.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Rotated rotate(String raw) {
        RefreshToken token = repo.findByTokenHashForUpdate(hash(raw)).orElseThrow(RefreshTokenService::invalid);
        if (token.isRevoked()) {
            repo.revokeAllByUserId(token.getUserId());
            throw invalid();
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw invalid();
        }
        token.revoke();
        repo.save(token); // Spring Data JDBC nema dirty checking: eksplicitni save je obavezan
        return new Rotated(token.getUserId(), issue(token.getUserId()));
    }

    @Transactional
    public void revoke(String raw) {
        repo.findByTokenHashForUpdate(hash(raw)).ifPresent(t -> {
            t.revoke();
            repo.save(t);
        });
    }

    static String hash(String raw) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                "Sesija nije valjana. Prijavite se ponovno.");
    }
}