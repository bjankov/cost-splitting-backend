package hr.algebra.costsplittingbackend.split.dto;

import hr.algebra.costsplittingbackend.split.model.SplitMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

/*
 * Ulazni DTO za POST /api/split/calculate (Developer 2 - Split).
 * Samo oblik JSON-a i osnovna validacija (Bean Validation). Pravila podjele provjerava
 * domena (SplitRequest + strategije), a ne DTO. Domenu ne puštamo da ovisi o HTTP sloju.
 *
 * "value" značenje: EQUAL se ignorira, RATIO je težina (> 0), EXACT je iznos u centima.
 */
public record SplitCalculateRequest(
        @Min(value = 0, message = "Iznos ne smije biti negativan.")
        long totalCents,

        @NotNull(message = "Način podjele je obavezan.")
        SplitMode mode,

        @NotEmpty(message = "Potreban je barem jedan sudionik.")
        @Valid
        List<Participant> participants
) {
    public record Participant(
            @NotNull(message = "ID sudionika je obavezan.") UUID id,
            long value
    ) {}
}
