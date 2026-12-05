package hr.algebra.costsplittingbackend.split.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Ulaz za jednog sudionika. Značenje {@code value} ovisi o načinu:
 * EQUAL se ignorira, RATIO je težina (> 0), EXACT je iznos u centima (>= 0).
 */
public record ShareInput(UUID participantId, long value) {

    public ShareInput {
        Objects.requireNonNull(participantId, "participantId");
    }

    public static ShareInput equalShare(UUID participantId) {
        return new ShareInput(participantId, 0);
    }
}
