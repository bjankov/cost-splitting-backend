package hr.algebra.costsplittingbackend.split.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.strategy.SplitStrategy;
import org.springframework.stereotype.Component;

/**
 * Određuje što se korisniku smije ponuditi prije podjele (pravila iz #105).
 *
 * SOLID - S: samo pravila ponude; ne računa podjelu.
 * SOLID - I: UI/controller koristi ovu klasu za opcije, a SplitCalculator za izračun; nijedan ne ovisi
 *            o metodama onog drugog.
 * SOLID - O: dostupni načini izvode se iz registriranih strategija, pa nova strategija postaje ponuđena
 *            bez izmjene ove klase.
 */
@Component
public class SplitSetup {

    public record Options(Set<SplitScope> scopes, Set<SplitMode> modes) {}

    private final Set<SplitMode> modes;

    public SplitSetup(List<SplitStrategy> strategies) {
        EnumSet<SplitMode> m = EnumSet.noneOf(SplitMode.class);
        strategies.forEach(s -> m.add(s.mode()));
        this.modes = Collections.unmodifiableSet(m);
    }

    public Options availableOptions(int itemCount, int participantCount) {
        if (participantCount < 1) {
            throw new SplitInputException("NO_PARTICIPANTS", "Potreban je barem jedan sudionik.");
        }
        EnumSet<SplitScope> scopes = EnumSet.of(SplitScope.WHOLE_BILL);
        if (itemCount >= participantCount) {
            scopes.add(SplitScope.PER_ITEM); // s manje stavki nego sudionika podjela po stavci nema smisla
        }
        return new Options(Collections.unmodifiableSet(scopes), modes);
    }
}
