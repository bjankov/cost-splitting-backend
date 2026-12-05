package hr.algebra.costsplittingbackend.split.exception;

/**
 * Neispravan ulaz za podjelu (korisnička greška).
 *
 * SOLID - S: domena ne ovisi o HTTP-u (za razliku od ApiException koji nosi HttpStatus);
 * pretvorba u HTTP odgovor je odgovornost {@link SplitExceptionHandler}.
 */
public class SplitInputException extends RuntimeException {
    private final String code;

    public SplitInputException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() { return code; }
}
