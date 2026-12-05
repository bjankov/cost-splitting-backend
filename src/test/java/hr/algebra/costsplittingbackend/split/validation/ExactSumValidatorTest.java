package hr.algebra.costsplittingbackend.split.validation;

import static hr.algebra.costsplittingbackend.split.SplitTestData.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import hr.algebra.costsplittingbackend.split.exception.ConsistencyError;
import hr.algebra.costsplittingbackend.split.model.Share;
import org.junit.jupiter.api.Test;

class ExactSumValidatorTest {

    private final SumValidator validator = new ExactSumValidator();

    @Test
    void acceptsMatchingSum() {
        assertDoesNotThrow(() -> validator.validate(1000, List.of(new Share(id(1), 600), new Share(id(2), 400))));
    }

    @Test
    void rejectsSmallerSumAndReportsBothValues() {
        ConsistencyError e = assertThrows(ConsistencyError.class,
                () -> validator.validate(1000, List.of(new Share(id(1), 600), new Share(id(2), 399))));
        assertEquals(1000, e.getExpectedCents());
        assertEquals(999, e.getActualCents());
    }

    @Test
    void rejectsLargerSum() {
        assertThrows(ConsistencyError.class,
                () -> validator.validate(1000, List.of(new Share(id(1), 600), new Share(id(2), 401))));
    }

    @Test
    void rejectsEmptySharesForPositiveTotal() {
        assertThrows(ConsistencyError.class, () -> validator.validate(1, List.of()));
    }

    @Test
    void acceptsZeroTotalWithZeroShares() {
        assertDoesNotThrow(() -> validator.validate(0, List.of(new Share(id(1), 0))));
    }
}
