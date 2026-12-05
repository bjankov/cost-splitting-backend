package hr.algebra.costsplittingbackend.split.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.rounding.PositionalRemainderRounding;
import hr.algebra.costsplittingbackend.split.rounding.RoundingPolicy;
import hr.algebra.costsplittingbackend.split.strategy.EqualSplitStrategy;
import hr.algebra.costsplittingbackend.split.strategy.ExactSplitStrategy;
import hr.algebra.costsplittingbackend.split.strategy.RatioSplitStrategy;
import org.junit.jupiter.api.Test;

class SplitSetupTest {

    private final RoundingPolicy rounding = new PositionalRemainderRounding();
    private final SplitSetup setup = new SplitSetup(List.of(
            new EqualSplitStrategy(rounding), new RatioSplitStrategy(rounding), new ExactSplitStrategy()));

    @Test
    void perItemNotOfferedWhenFewerItemsThanParticipants() {
        assertEquals(Set.of(SplitScope.WHOLE_BILL), setup.availableOptions(2, 3).scopes());
    }

    @Test
    void perItemOfferedWhenItemsAtLeastParticipants() {
        assertTrue(setup.availableOptions(3, 3).scopes().contains(SplitScope.PER_ITEM));
        assertTrue(setup.availableOptions(5, 3).scopes().contains(SplitScope.PER_ITEM));
    }

    @Test
    void wholeBillIsAlwaysOffered() {
        assertTrue(setup.availableOptions(0, 1).scopes().contains(SplitScope.WHOLE_BILL));
    }

    @Test
    void modesComeFromRegisteredStrategies() {
        assertEquals(Set.of(SplitMode.EQUAL, SplitMode.RATIO, SplitMode.EXACT), setup.availableOptions(1, 1).modes());
        var onlyEqual = new SplitSetup(List.of(new EqualSplitStrategy(rounding)));
        assertEquals(Set.of(SplitMode.EQUAL), onlyEqual.availableOptions(1, 1).modes());
    }

    @Test
    void rejectsZeroParticipants() {
        assertThrows(SplitInputException.class, () -> setup.availableOptions(3, 0));
    }
}
