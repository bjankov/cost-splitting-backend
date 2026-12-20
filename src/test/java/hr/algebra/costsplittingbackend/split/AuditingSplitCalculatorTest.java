package hr.algebra.costsplittingbackend.split;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Decorator (Developer 2): isti rezultat kao omatani calculator + brojanje poziva. */
class AuditingSplitCalculatorTest {

    private static final UUID A = new UUID(0, 1);
    private static final SplitRequest REQUEST =
            SplitRequest.builder().totalCents(500).mode(SplitMode.EQUAL).participant(A).build();

    @Test
    void returnsExactlyWhatDelegateReturns_andCountsSuccess() {
        List<Share> expected = List.of(new Share(A, 500));
        AuditingSplitCalculator decorator = new AuditingSplitCalculator(r -> expected);

        assertSame(expected, decorator.calculate(REQUEST));
        assertEquals(1, decorator.successfulCalculations());
        assertEquals(0, decorator.failedCalculations());
    }

    @Test
    void rethrowsSameExceptionAndCountsFailure() {
        SplitInputException boom = new SplitInputException("X", "greška");
        AuditingSplitCalculator decorator = new AuditingSplitCalculator(r -> { throw boom; });

        assertSame(boom, assertThrows(SplitInputException.class, () -> decorator.calculate(REQUEST)));
        assertEquals(1, decorator.failedCalculations());
    }
}
