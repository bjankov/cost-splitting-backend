package hr.algebra.costsplittingbackend.split;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import hr.algebra.costsplittingbackend.split.strategy.SplitStrategy;
import hr.algebra.costsplittingbackend.split.validation.SumValidator;
import org.springframework.stereotype.Service;

/**
 * Orkestrator podjele: odabere strategiju, pokrene je i provjeri zbroj. Ne računa ništa sam.
 *
 * SOLID - S: jedina odgovornost je koordinacija (računanje = strategije, zaokruživanje = RoundingPolicy,
 *            provjera = SumValidator).
 * SOLID - O: strategije dolaze kao List<SplitStrategy> koju Spring skupi iz svih @Component klasa;
 *            nova strategija se registrira sama, ovaj kod ostaje isti.
 * SOLID - L: engine poziva strategije samo kroz sučelje i oslanja se na njihov ugovor; zato smije
 *            zamijeniti bilo koju drugu.
 * SOLID - D: sve tri ovisnosti su apstrakcije koje se ubrizgavaju kroz konstruktor.
 */
@Service
public class SplitEngine implements SplitCalculator {

    private final Map<SplitMode, SplitStrategy> strategies;
    private final SumValidator validator;

    public SplitEngine(List<SplitStrategy> strategies, SumValidator validator) {
        Map<SplitMode, SplitStrategy> byMode = new EnumMap<>(SplitMode.class);
        for (SplitStrategy s : strategies) {
            if (byMode.put(s.mode(), s) != null) {
                throw new IllegalStateException("Više strategija za način " + s.mode());
            }
        }
        this.strategies = Collections.unmodifiableMap(byMode);
        this.validator = validator;
    }

    @Override
    public List<Share> calculate(SplitRequest request) {
        SplitStrategy strategy = strategies.get(request.mode());
        if (strategy == null) {
            throw new SplitInputException("UNSUPPORTED_MODE", "Način podjele nije podržan: " + request.mode());
        }
        List<Share> shares = strategy.split(request);
        validator.validate(request.totalCents(), shares);
        return shares;
    }
}
