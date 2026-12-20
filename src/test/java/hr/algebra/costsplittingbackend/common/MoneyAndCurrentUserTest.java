package hr.algebra.costsplittingbackend.common;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

/** UNIT test (Dev 1/4): pomoćne klase Money (formatiranje iznosa) i CurrentUser (ID iz JWT-a). */
class MoneyAndCurrentUserTest {

    @Test
    void money_formatsCentsWithTwoDecimals() {
        assertEquals("12,50 EUR", Money.format(1250));
        assertEquals("0,05 EUR", Money.format(5));
        assertEquals("0,00 EUR", Money.format(0));
        assertEquals("1234,56 EUR", Money.format(123456));
    }

    @Test
    void money_formatsNegativeAmounts() {
        assertEquals("-3,10 EUR", Money.format(-310));
    }

    @Test
    void currentUser_readsIdFromJwtSubject() {
        UUID id = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(id.toString()).build();

        assertEquals(id, CurrentUser.id(jwt));
    }

    @Test
    void currentUser_rejectsNonUuidSubject() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject("nije-uuid").build();

        assertThrows(IllegalArgumentException.class, () -> CurrentUser.id(jwt));
    }
}
