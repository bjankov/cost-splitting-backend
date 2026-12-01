package hr.algebra.costsplittingbackend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OAuthLoginRequest(
        @NotBlank @Size(max = 8192) String idToken,
        @Size(max = 100) String fullName) {}