package hr.algebra.costsplittingbackend.split.strategy;

import hr.algebra.costsplittingbackend.split.SplitEngine;
import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;

import java.util.List;

/**
 * IZMJENA POSTOJEĆE KLASE (Developer 2 - Split)  -  SAMO ZAMIJENI KOMENTAR; kod ostaje isti.
 *
 * ======================================================================================
 * OBRAZAC: Strategy (Behavioral)  -  već implementiran, ovdje samo dokumentiran
 * ======================================================================================
 *
 * PROBLEM: Trošak se može podijeliti na više načina (jednako, po omjeru, po točnim iznosima),
 *   a novi se mogu dodavati. Jedan veliki if/switch u engineu bi rastao uz svaki novi način.
 *
 * ZAŠTO BAŠ STRATEGY: Svaki algoritam živi u svojoj klasi iza zajedničkog sučelja, a engine
 *   ("Context") bira jednu u TRENUTKU IZVOĐENJA prema {@link SplitMode}. Algoritmi su
 *   zamjenjivi bez mijenjanja klijenta.
 *
 * KAKO RADI: Spring skupi sve @Component implementacije u List<SplitStrategy>,
 *   {@link SplitEngine} ih složi u EnumMap po mode(), i za svaki zahtjev pozove onu čiji
 *   mode odgovara zahtjevu.
 *
 * ULOGE: Strategy = ovo sučelje | ConcreteStrategy = Equal/Ratio/ExactSplitStrategy |
 *        Context = SplitEngine
 *
 * SOLID - O: novi način podjele = nova klasa koja implementira ovo sučelje (+ jedna konstanta u SplitMode);
 *            {@link SplitEngine} se ne mijenja.
 * SOLID - I: samo dvije metode; strategija ne zna ništa o validaciji zbroja ni o opcijama u UI-ju.
 *
 * SOLID - L (ugovor koji MORA ispuniti svaka implementacija):
 *  1. {@code mode()} vraća mod za koji je strategija zadužena;
 *  2. rezultat ima isti broj i redoslijed sudionika kao {@code request.inputs()};
 *  3. nijedan udio nije negativan, a zbroj udjela je točno {@code request.totalCents()};
 *  4. isti zahtjev uvijek daje isti rezultat (deterministično);
 *  5. neispravan ulaz za taj mod prijavljuje se isključivo kao {@link SplitInputException}.
 * Ugovor provjerava {@code SplitStrategyContract} nad svakom implementacijom.
 */
public interface SplitStrategy {
    SplitMode mode();
    List<Share> split(SplitRequest request);
}
