package hr.algebra.costsplittingbackend.split.strategy;

import static hr.algebra.costsplittingbackend.split.SplitTestData.amounts;
import static hr.algebra.costsplittingbackend.split.SplitTestData.inputs;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.rounding.PositionalRemainderRounding;
import hr.algebra.costsplittingbackend.split.strategy.SplitStrategyContract;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import org.junit.jupiter.api.Test;

class RatioSplitStrategyTest extends SplitStrategyContract {

    private final RatioSplitStrategy strategy = new RatioSplitStrategy(new PositionalRemainderRounding());

    @Override SplitStrategy strategy() { return strategy; }

    @Override
    List<SplitRequest> validRequests() {
        return List.of(
                new SplitRequest(100, SplitMode.RATIO, inputs(1, 2)),
                new SplitRequest(1000, SplitMode.RATIO, inputs(1, 1, 1)),
                new SplitRequest(1001, SplitMode.RATIO, inputs(3, 5, 7)),
                new SplitRequest(0, SplitMode.RATIO, inputs(2, 3)));
    }

    @Test
    void splitsProportionallyAndGivesRemainderToFirst() {
        var shares = strategy.split(new SplitRequest(100, SplitMode.RATIO, inputs(1, 2)));
        assertArrayEquals(new long[]{34, 66}, amounts(shares));
    }

    @Test
    void rejectsNonPositiveWeight() {
        var zero = new SplitRequest(100, SplitMode.RATIO, inputs(1, 0));
        var negative = new SplitRequest(100, SplitMode.RATIO, inputs(1, -2));
        assertEquals("INVALID_WEIGHT", assertThrows(SplitInputException.class, () -> strategy.split(zero)).getCode());
        assertThrows(SplitInputException.class, () -> strategy.split(negative));
    }
}
