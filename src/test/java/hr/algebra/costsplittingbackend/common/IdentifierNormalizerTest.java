package hr.algebra.costsplittingbackend.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IdentifierNormalizerTest {

    @Test void emailIsTrimmedAndLowercased() {
        assertEquals("a@b.com", IdentifierNormalizer.email("  A@B.com "));
    }

    @Test void blankEmailBecomesNull() {
        assertNull(IdentifierNormalizer.email("   "));
        assertNull(IdentifierNormalizer.email(null));
    }

    @Test void phoneStripsSeparators() {
        assertEquals("+385912345678", IdentifierNormalizer.phone("+385 (91) 234-5678"));
    }

    @Test void blankPhoneBecomesNull() {
        assertNull(IdentifierNormalizer.phone(""));
    }

    @Test void invalidPhoneThrows() {
        assertThrows(ApiException.class, () -> IdentifierNormalizer.phone("0912345678"));
        assertThrows(ApiException.class, () -> IdentifierNormalizer.phone("+0123456789"));
        assertThrows(ApiException.class, () -> IdentifierNormalizer.phone("+12345"));
    }
}