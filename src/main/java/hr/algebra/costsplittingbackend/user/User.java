package hr.algebra.costsplittingbackend.user;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("users")
public class User {

    @Id
    private UUID id;               // null dok se ne spremi; UUID generira baza
    private String email;
    private String phone;
    private String passwordHash;
    private String fullName;
    private String role = "USER";
    private boolean enabled = true;
    private boolean emailVerified;
    private Instant createdAt = Instant.now();

    protected User() {}

    public static User withPassword(String email, String phone, String passwordHash, String fullName) {
        User u = new User();
        u.email = email;
        u.phone = phone;
        u.passwordHash = passwordHash;
        u.fullName = fullName;
        u.emailVerified = false;
        return u;
    }

    /** Za OAuth korisnike (bez lozinke). Email je potvrđen od providera. */
    public static User fromSocial(String email, String fullName) {
        User u = new User();
        u.email = email;
        u.fullName = fullName;
        u.emailVerified = email != null;
        return u;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public boolean isEnabled() { return enabled; }
    public boolean isEmailVerified() { return emailVerified; }
}