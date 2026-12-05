package hr.algebra.costsplittingbackend.split.rounding;

/**
 * Pravilo kako se iznos u centima raspodjeljuje po težinama bez gubitka centa.
 *
 * SOLID - S: zaokruživanje je jedina odgovornost ove apstrakcije; strategije ga ne implementiraju same.
 * SOLID - D: Equal i Ratio strategija ovise o ovom sučelju, ne o konkretnoj implementaciji.
 * SOLID - I: jedna metoda.
 */
public interface RoundingPolicy {
    /**
     * @param weights težine, sve > 0
     * @return iznosi istog redoslijeda kao težine, zbroj je točno {@code totalCents}
     */
    long[] allocate(long totalCents, long[] weights);
}
