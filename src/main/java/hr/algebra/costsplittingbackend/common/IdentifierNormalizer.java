package hr.algebra.costsplittingbackend.common;

import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

public final class IdentifierNormalizer {

    private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private IdentifierNormalizer() {}

    /** @return normaliziran email (trim, lowercase) ili null ako je prazan. */
    public static String email(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    /** @return telefon u E.164 formatu ili null ako je prazan; baca 400 ako format nije ispravan. */
    public static String phone(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String p = raw.trim().replaceAll("[\\s\\-()]", "");
        if (!E164.matcher(p).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHONE",
                    "Telefon mora biti u međunarodnom formatu, npr. +385912345678.");
        }
        return p;
    }
}