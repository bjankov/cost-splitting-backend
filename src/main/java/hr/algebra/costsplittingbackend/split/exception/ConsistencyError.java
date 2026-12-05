package hr.algebra.costsplittingbackend.split.exception;

/**
 * Zbroj izračunatih udjela ne odgovara ukupnom iznosu (nepoštivanje invarijante, ne korisnička greška).
 * Iznosi su u centima.
 */
public class ConsistencyError extends RuntimeException {
    private final long expectedCents;
    private final long actualCents;

    public ConsistencyError(long expectedCents, long actualCents) {
        super("Zbroj udjela (" + actualCents + ") ne odgovara ukupnom iznosu (" + expectedCents + ").");
        this.expectedCents = expectedCents;
        this.actualCents = actualCents;
    }

    public long getExpectedCents() { return expectedCents; }
    public long getActualCents() { return actualCents; }
}
