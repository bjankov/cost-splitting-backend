package hr.algebra.costsplittingbackend.split.strategy;

import static hr.algebra.costsplittingbackend.split.SplitTestData.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import hr.algebra.costsplittingbackend.split.rounding.PositionalRemainderRounding;
import org.junit.jupiter.api.Test;

class EqualSplitStrategyTest extends SplitStrategyContract {

    private final EqualSplitStrategy strategy = new EqualSplitStrategy(new PositionalRemainderRounding());

    @Override SplitStrategy strategy() { return strategy; }

    @Override
    List<SplitRequest> validRequests() {
        return List.of(
                new SplitRequest(1000, SplitMode.EQUAL, equalInputs(3)),
                new SplitRequest(1000, SplitMode.EQUAL, equalInputs(4)),
                new SplitRequest(1, SplitMode.EQUAL, equalInputs(3)),
                new SplitRequest(0, SplitMode.EQUAL, equalInputs(2)),
                new SplitRequest(999, SplitMode.EQUAL, equalInputs(1)));
    }

    @Test
    void remainderGoesToFirstParticipantsByPosition() {
        var shares = strategy.split(new SplitRequest(1000, SplitMode.EQUAL, equalInputs(3)));
        assertArrayEquals(new long[]{334, 333, 333}, amounts(shares));
    }
}
