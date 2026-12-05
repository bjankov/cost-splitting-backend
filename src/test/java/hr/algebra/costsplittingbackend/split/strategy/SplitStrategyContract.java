package hr.algebra.costsplittingbackend.split.strategy;

import static hr.algebra.costsplittingbackend.split.SplitTestData.sum;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import org.junit.jupiter.api.Test;

/**
 * SOLID - L: isti ugovor se izvršava nad SVAKOM strategijom. Ako nova strategija ne prođe ove testove,
 * ne može zamijeniti ostale. Konkretni testovi samo daju strategiju i ispravne zahtjeve.
 */
abstract class SplitStrategyContract {

    abstract SplitStrategy strategy();

    /** Zahtjevi ispravni za taj način, uključujući i one koji ne dijele bez ostatka. */
    abstract List<SplitRequest> validRequests();

    @Test
    void reportsModeOfItsRequests() {
        for (SplitRequest r : validRequests()) {
            assertEquals(r.mode(), strategy().mode());
        }
    }

    @Test
    void sharesSumExactlyToTotal() {
        for (SplitRequest r : validRequests()) {
            assertEquals(r.totalCents(), sum(strategy().split(r)));
        }
    }

    @Test
    void keepsParticipantsAndOrder() {
        for (SplitRequest r : validRequests()) {
            List<java.util.UUID> expected = r.inputs().stream().map(ShareInput::participantId).toList();
            List<java.util.UUID> actual = strategy().split(r).stream().map(Share::participantId).toList();
            assertEquals(expected, actual);
        }
    }

    @Test
    void sharesAreNeverNegative() {
        for (SplitRequest r : validRequests()) {
            strategy().split(r).forEach(s -> assertTrue(s.amountCents() >= 0));
        }
    }

    @Test
    void isDeterministic() {
        for (SplitRequest r : validRequests()) {
            assertEquals(strategy().split(r), strategy().split(r));
        }
    }
}
