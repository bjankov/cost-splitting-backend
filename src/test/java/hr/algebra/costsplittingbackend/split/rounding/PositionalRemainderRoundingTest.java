package hr.algebra.costsplittingbackend.split.rounding;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class PositionalRemainderRoundingTest {

    private final RoundingPolicy rounding = new PositionalRemainderRounding();

    @Test
    void neverLosesACent() {
        long[] result = rounding.allocate(1001, new long[]{3, 5, 7});
        assertEquals(1001, Arrays.stream(result).sum());
    }

    @Test
    void sameInputGivesSameOutput() {
        long[] w = {1, 1, 1};
        assertArrayEquals(rounding.allocate(1000, w), rounding.allocate(1000, w));
    }

    @Test
    void handlesHugeAmountsWithoutOverflow() {
        long total = 9_000_000_000_000_000L;
        long[] result = rounding.allocate(total, new long[]{1_000_000, 3_000_000});
        assertEquals(total, Arrays.stream(result).sum());
    }

    @Test
    void rejectsNonPositiveWeights() {
        assertThrows(IllegalArgumentException.class, () -> rounding.allocate(100, new long[]{1, 0}));
    }
}
