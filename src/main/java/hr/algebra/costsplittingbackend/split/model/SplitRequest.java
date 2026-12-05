package hr.algebra.costsplittingbackend.split.model;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;

import java.util.List;
import java.util.Objects;

/**
 * Zahtjev za podjelu. Ne može se kreirati u neispravnom stanju (validacija u konstruktoru),
 * pa strategije ne moraju ponavljati osnovne provjere.
 */
public record SplitRequest(long totalCents, SplitMode mode, List<ShareInput> inputs) {

    public SplitRequest {
        Objects.requireNonNull(mode, "mode");
        if (totalCents < 0) {
            throw new SplitInputException("INVALID_TOTAL", "Ukupni iznos ne smije biti negativan.");
        }
        inputs = List.copyOf(inputs);
        if (inputs.isEmpty()) {
            throw new SplitInputException("NO_PARTICIPANTS", "Potreban je barem jedan sudionik.");
        }
        long distinct = inputs.stream().map(ShareInput::participantId).distinct().count();
        if (distinct != inputs.size()) {
            throw new SplitInputException("DUPLICATE_PARTICIPANT", "Sudionik se ne smije ponavljati.");
        }
    }
}
