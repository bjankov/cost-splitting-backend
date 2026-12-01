package hr.algebra.costsplittingbackend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Email ili telefon je obavezan.") @Size(max = 254) String identifier,
        @NotBlank(message = "Lozinka je obavezna.") @Size(max = 72) String password) {}