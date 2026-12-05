package hr.algebra.costsplittingbackend.split;

import static hr.algebra.costsplittingbackend.split.SplitTestData.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import hr.algebra.costsplittingbackend.split.exception.ConsistencyError;
import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import hr.algebra.costsplittingbackend.split.rounding.PositionalRemainderRounding;
import hr.algebra.costsplittingbackend.split.rounding.RoundingPolicy;
import hr.algebra.costsplittingbackend.split.strategy.EqualSplitStrategy;
import hr.algebra.costsplittingbackend.split.strategy.ExactSplitStrategy;
import hr.algebra.costsplittingbackend.split.strategy.SplitStrategy;
import hr.algebra.costsplittingbackend.split.validation.ExactSumValidator;
import hr.algebra.costsplittingbackend.split.validation.SumValidator;
import org.junit.jupiter.api.Test;

/** Čisti unit testovi bez Spring konteksta: SOLID - D omogućuje ručno slaganje ovisnosti. */
class SplitEngineTest {

    private final RoundingPolicy rounding = new PositionalRemainderRounding();
    private final SumValidator validator = new ExactSumValidator();

    private SplitEngine engineWith(SplitStrategy... strategies) {
        return new SplitEngine(List.of(strategies), validator);
    }

    @Test
    void delegatesToStrategyForRequestedMode() {
        SplitEngine engine = engineWith(new EqualSplitStrategy(rounding), new ExactSplitStrategy());
        var shares = engine.calculate(new SplitRequest(1000, SplitMode.EXACT, inputs(100, 900)));
        assertArrayEquals(new long[]{100, 900}, amounts(shares));
    }

    @Test
    void worksThroughNarrowSplitCalculatorInterface() {
        SplitCalculator calculator = engineWith(new EqualSplitStrategy(rounding));
        assertEquals(1000, sum(calculator.calculate(new SplitRequest(1000, SplitMode.EQUAL, equalInputs(3)))));
    }

    /** SOLID - D + O: lažna strategija se ubacuje bez ikakve izmjene engine-a. */
    @Test
    void throwsConsistencyErrorWhenStrategyReturnsWrongSum() {
        SplitStrategy broken = new SplitStrategy() {
            @Override public SplitMode mode() { return SplitMode.EQUAL; }
            @Override public List<Share> split(SplitRequest r) {
                return List.of(new Share(r.inputs().get(0).participantId(), r.totalCents() - 1));
            }
        };
        SplitEngine engine = engineWith(broken);
        var request = new SplitRequest(1000, SplitMode.EQUAL, equalInputs(1));
        ConsistencyError e = assertThrows(ConsistencyError.class, () -> engine.calculate(request));
        assertEquals(1000, e.getExpectedCents());
        assertEquals(999, e.getActualCents());
    }

    @Test
    void rejectsModeWithoutRegisteredStrategy() {
        SplitEngine engine = engineWith(new EqualSplitStrategy(rounding));
        var request = new SplitRequest(1000, SplitMode.RATIO, inputs(1, 2));
        assertEquals("UNSUPPORTED_MODE", assertThrows(SplitInputException.class, () -> engine.calculate(request)).getCode());
    }

    @Test
    void failsFastWhenTwoStrategiesClaimSameMode() {
        assertThrows(IllegalStateException.class,
                () -> engineWith(new EqualSplitStrategy(rounding), new EqualSplitStrategy(rounding)));
    }

    @Test
    void requestRejectsEmptyAndDuplicateParticipants() {
        assertEquals("NO_PARTICIPANTS",
                assertThrows(SplitInputException.class, () -> new SplitRequest(100, SplitMode.EQUAL, List.of())).getCode());
        var dup = List.of(ShareInput.equalShare(id(1)), ShareInput.equalShare(id(1)));
        assertEquals("DUPLICATE_PARTICIPANT",
                assertThrows(SplitInputException.class, () -> new SplitRequest(100, SplitMode.EQUAL, dup)).getCode());
    }

    @Test
    void requestRejectsNegativeTotal() {
        assertThrows(SplitInputException.class, () -> new SplitRequest(-1, SplitMode.EQUAL, equalInputs(1)));
    }
}
