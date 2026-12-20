package hr.algebra.costsplittingbackend.auth.dto;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.auth.OAuthProperties;
import java.util.List;
import org.junit.jupiter.api.Test;

/** UNIT test (Dev 1): kompaktni konstruktori DTO-a i konfiguracijskih zapisa (normalizacija ulaza). */
class RegisterRequestTest {

    @Test
    void emailIsTrimmedAndNullIsKept() {
        assertEquals("a@b.hr", new RegisterRequest("  a@b.hr ", null, "Lozinka123", "Ana").email());
        assertNull(new RegisterRequest(null, null, "Lozinka123", "Ana").email());
    }

    @Test
    void oauthProperties_replaceMissingSectionsWithEmptyDefaults() {
        OAuthProperties props = new OAuthProperties(null, null);

        assertTrue(props.google().clientIds().isEmpty());
        assertEquals("", props.apple().clientId());
    }

    @Test
    void oauthProperties_nestedRecordsNormalizeNulls() {
        assertTrue(new OAuthProperties.Google(null).clientIds().isEmpty());
        assertEquals("", new OAuthProperties.Apple(null).clientId());
        assertEquals(List.of("a"), new OAuthProperties.Google(List.of("a")).clientIds());
        assertEquals("id", new OAuthProperties(null, new OAuthProperties.Apple("id")).apple().clientId());
    }
}
