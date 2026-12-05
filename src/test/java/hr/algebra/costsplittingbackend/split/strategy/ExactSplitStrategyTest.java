package hr.algebra.costsplittingbackend.split.strategy;

import static hr.algebra.costsplittingbackend.split.SplitTestData.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import org.junit.jupiter.api.Test;

class ExactSplitStrategyTest extends SplitStrategyContract {

    private final ExactSplitStrategy strategy = new ExactSplitStrategy();

    @Override SplitStrategy strategy() { return strategy; }

    @Override
    List<SplitRequest> validRequests() {
        return List.of(
                new SplitRequest(1000, SplitMode.EXACT, inputs(250, 750)),
                new SplitRequest(1000, SplitMode.EXACT, inputs(0, 1000)),
                new SplitRequest(0, SplitMode.EXACT, inputs(0, 0)));
    }

    @Test
    void returnsExactlyTheEnteredAmounts() {
        var shares = strategy.split(new SplitRequest(1000, SplitMode.EXACT, inputs(250, 750)));
        assertArrayEquals(new long[]{250, 750}, amounts(shares));
    }

    @Test
    void blocksWhenSumDiffersFromTotal() {
        var request = new SplitRequest(1000, SplitMode.EXACT, inputs(250, 700));
        assertEquals("EXACT_SUM_MISMATCH", assertThrows(SplitInputException.class, () -> strategy.split(request)).getCode());
    }

    @Test
    void rejectsNegativeAmount() {
        var request = new SplitRequest(1000, SplitMode.EXACT, inputs(-100, 1100));
        assertThrows(SplitInputException.class, () -> strategy.split(request));
    }
}
