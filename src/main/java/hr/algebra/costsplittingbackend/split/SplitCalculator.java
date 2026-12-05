package hr.algebra.costsplittingbackend.split;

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
