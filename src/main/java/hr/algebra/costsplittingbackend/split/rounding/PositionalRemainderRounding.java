package hr.algebra.costsplittingbackend.split.rounding;

import java.math.BigInteger;

import hr.algebra.costsplittingbackend.split.rounding.RoundingPolicy;
import org.springframework.stereotype.Component;

/**
 * Svatko dobije donji cijeli dio svog udjela; preostali centi (uvijek manje od broja sudionika)
 * dijele se po jedan, redom po poziciji sudionika. Deterministično je i bez gubitka centa.
 */
@Component
public class PositionalRemainderRounding implements RoundingPolicy {

    @Override
    public long[] allocate(long totalCents, long[] weights) {
        BigInteger weightSum = BigInteger.ZERO;
        for (long w : weights) {
            if (w <= 0) throw new IllegalArgumentException("Težina mora biti veća od nule.");
            weightSum = weightSum.add(BigInteger.valueOf(w));
        }
        BigInteger total = BigInteger.valueOf(totalCents);
        long[] result = new long[weights.length];
        long assigned = 0;
        for (int i = 0; i < weights.length; i++) {
            result[i] = total.multiply(BigInteger.valueOf(weights[i])).divide(weightSum).longValueExact();
            assigned += result[i];
        }
        long remainder = totalCents - assigned; // 0 <= remainder < weights.length
        for (int i = 0; remainder > 0; i++, remainder--) {
            result[i]++;
        }
        return result;
    }
}
