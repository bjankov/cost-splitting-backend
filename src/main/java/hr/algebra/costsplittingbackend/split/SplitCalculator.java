package hr.algebra.costsplittingbackend.split;

import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;

import java.util.List;

/**
 * Jedino što ostatak aplikacije (controller, kasnije Salda/ledger) treba znati o podjeli.
 *
 * SOLID - I: uzak ugovor od jedne metode; klijent ne vidi strategije, validator ni zaokruživanje.
 * SOLID - D: klijenti ovise o ovoj apstrakciji, ne o {@link SplitEngine}.
 */
public interface SplitCalculator {
    List<Share> calculate(SplitRequest request);
}
