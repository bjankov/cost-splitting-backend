package hr.algebra.costsplittingbackend.auth.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @Email(message = "Neispravan email.")
        @Size(max = 254, message = "Email je predug.")
        String email,

        @Size(max = 20, message = "Telefon je predug.")
        String phone,

        @NotBlank(message = "Lozinka je obavezna.")
        @Size(min = 8, max = 72, message = "Lozinka mora imati 8 do 72 znaka.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Lozinka mora sadržavati slovo i broj.")
        String password,

        @NotBlank(message = "Ime je obavezno.")
        @Size(max = 100, message = "Ime je predugo.")
        String fullName
) {
    public RegisterRequest {
        if (email != null) {
            email = email.trim();
        }
    }
}