package hr.algebra.costsplittingbackend.auth;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RegistrationTest extends AbstractIntegrationTest {

    private static final String URL = "/api/auth/register";

    @Test
    void registersWithEmail_normalizesToLowercase_andNeverReturnsPassword() throws Exception {
        postJson(URL, """
                {"email":"  Ana@Example.COM ","password":"Lozinka123","fullName":"Ana"}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("ana@example.com"))
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registersWithPhone_normalizesFormatting() throws Exception {
        postJson(URL, """
                {"phone":"+385 91 234-5678","password":"Lozinka123","fullName":"Ivo"}""")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.phone").value("+385912345678"));
    }

    @Test
    void registersWithBothEmailAndPhone() throws Exception {
        postJson(URL, """
                {"email":"a@b.com","phone":"+385912345678","password":"Lozinka123","fullName":"Ana"}""")
            .andExpect(status().isCreated());
    }

    @Test
    void passwordIsStoredHashed() throws Exception {
        postJson(URL, """
                {"email":"a@b.com","password":"Lozinka123","fullName":"Ana"}""").andExpect(status().isCreated());
        String hash = jdbc.queryForObject("SELECT password_hash FROM users WHERE email='a@b.com'", String.class);
        assertNotEquals("Lozinka123", hash);
        assertTrue(hash.startsWith("$2"));
    }

    @Test
    void rejectsWhenNeitherEmailNorPhone() throws Exception {
        postJson(URL, """
                {"password":"Lozinka123","fullName":"Ana"}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("CONTACT_REQUIRED"));
    }

    @Test
    void rejectsEmptyEmailAndPhone() throws Exception {
        postJson(URL, """
                {"email":"","phone":"","password":"Lozinka123","fullName":"Ana"}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("CONTACT_REQUIRED"));
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        postJson(URL, """
                {"email":"nije-email","password":"Lozinka123","fullName":"Ana"}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void rejectsInvalidPhone() throws Exception {
        postJson(URL, """
                {"phone":"091234567","password":"Lozinka123","fullName":"Ana"}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_PHONE"));
    }

    @Test
    void rejectsWeakPasswords() throws Exception {
        for (String pw : new String[]{"kratko1", "samoslova", "12345678"}) {
            postJson(URL, """
                    {"email":"a@b.com","password":"%s","fullName":"Ana"}""".formatted(pw))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        }
    }

    @Test
    void rejectsPasswordLongerThan72() throws Exception {
        postJson(URL, """
                {"email":"a@b.com","password":"%s","fullName":"Ana"}""".formatted("a1".repeat(40)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsMissingFullName() throws Exception {
        postJson(URL, """
                {"email":"a@b.com","password":"Lozinka123"}""")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        postJson(URL, "{nije json").andExpect(status().isBadRequest());
    }

    @Test
    void rejectsDuplicateEmail_caseInsensitive() throws Exception {
        postJson(URL, """
                {"email":"ana@example.com","password":"Lozinka123","fullName":"Ana"}""").andExpect(status().isCreated());
        postJson(URL, """
                {"email":"ANA@example.com","password":"Lozinka123","fullName":"Druga"}""")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void rejectsDuplicatePhone_evenWithDifferentFormatting() throws Exception {
        postJson(URL, """
                {"phone":"+385912345678","password":"Lozinka123","fullName":"Ana"}""").andExpect(status().isCreated());
        postJson(URL, """
                {"phone":"+385 91 234 5678","password":"Lozinka123","fullName":"Druga"}""")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("PHONE_TAKEN"));
    }
}