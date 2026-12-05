package hr.algebra.costsplittingbackend.split.validation;

import hr.algebra.costsplittingbackend.split.exception.ConsistencyError;
import hr.algebra.costsplittingbackend.split.model.Share;

import java.util.List;

/**
 * Zadnja provjera nakon izračuna.
 *
 * SOLID - S: provjera ispravnosti je odvojena od računanja.
 * SOLID - D: engine ovisi o sučelju pa se u testu može ubaciti lažna implementacija.
 */
public interface SumValidator {
    /** @throws ConsistencyError ako zbroj udjela nije točno {@code totalCents} */
    void validate(long totalCents, List<Share> shares);
}
