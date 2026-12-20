package hr.algebra.costsplittingbackend.split.model;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/*
 * IZMJENA POSTOJEĆE KLASE (Developer 2 - Split)  -  ZAMIJENI CIJELI SADRŽAJ DATOTEKE
 *
 * ======================================================================================
 * OBRAZAC: Builder (Creational)
 * ======================================================================================
 *
 * PROBLEM
 *   Konstruktor new SplitRequest(long, SplitMode, List<ShareInput>) traži da pozivatelj
 *   sam složi listu ShareInput objekata i pazi što "value" znači u kojem načinu
 *   (EQUAL ignorira, RATIO je težina, EXACT je iznos u centima). To je nečitljivo i lako
 *   pogrešno: new SplitRequest(1000, EXACT, inputs(250, 750)) ne govori što je što.
 *
 * ZAŠTO BAŠ BUILDER
 *   Zahtjev se sastavlja korak po korak iz više dijelova (iznos, način, sudionici) i
 *   uvijek mora završiti u VALIDNOM stanju. Builder daje čitljiv fluentni zapis, a
 *   validaciju i dalje radi jedan jedini kompaktni konstruktor recorda, pa se ne može
 *   zaobići (build() ne može napraviti neispravan zahtjev).
 *
 * KAKO RADI
 *   SplitRequest.builder()
 *       .totalCents(1000)
 *       .mode(SplitMode.RATIO)
 *       .participant(anaId, 1)       // težina 1
 *       .participant(ivoId, 3)       // težina 3
 *       .build();                    // poziva kompaktni konstruktor = validacija
 *   Za EQUAL: .participant(anaId) bez vrijednosti.
 *
 * KOMPATIBILNOST: postojeći konstruktor je netaknut, pa svi postojeći testovi i kod rade.
 *
 * ULOGE:  Builder = SplitRequest.Builder | Product = SplitRequest | Client = ExpenseService,
 *         SplitController
 *
 * Inače: zahtjev za podjelu. Ne može se kreirati u neispravnom stanju (validacija u konstruktoru),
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

    public static Builder builder() {
        return new Builder();
    }

    /** Fluentni graditelj; nije thread-safe i namijenjen je jednokratnoj upotrebi. */
    public static final class Builder {

        private long totalCents;
        private SplitMode mode = SplitMode.EQUAL;
        private final List<ShareInput> inputs = new ArrayList<>();

        private Builder() {}

        public Builder totalCents(long totalCents) {
            this.totalCents = totalCents;
            return this;
        }

        public Builder mode(SplitMode mode) {
            this.mode = mode;
            return this;
        }

        /** Sudionik bez vrijednosti (za EQUAL). */
        public Builder participant(UUID participantId) {
            inputs.add(ShareInput.equalShare(participantId));
            return this;
        }

        /** Sudionik s vrijednošću: težina (RATIO) ili iznos u centima (EXACT). */
        public Builder participant(UUID participantId, long value) {
            inputs.add(new ShareInput(participantId, value));
            return this;
        }

        public SplitRequest build() {
            return new SplitRequest(totalCents, mode, inputs);
        }
    }
}
