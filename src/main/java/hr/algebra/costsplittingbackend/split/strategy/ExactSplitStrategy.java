package hr.algebra.costsplittingbackend.split.strategy;

import java.util.List;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import org.springframework.stereotype.Component;

/** Točni iznosi po sudioniku; njihov zbroj mora biti jednak ukupnom iznosu. Zaokruživanje nije potrebno. */
@Component
public class ExactSplitStrategy implements SplitStrategy {

    @Override
    public SplitMode mode() { return SplitMode.EXACT; }

    @Override
    public List<Share> split(SplitRequest request) {
        List<ShareInput> inputs = request.inputs();
        long[] amounts = new long[inputs.size()];
        long sum = 0;
        for (int i = 0; i < amounts.length; i++) {
            long v = inputs.get(i).value();
            if (v < 0 || v > request.totalCents()) {
                throw new SplitInputException("INVALID_AMOUNT", "Iznos mora biti između 0 i ukupnog iznosa.");
            }
            amounts[i] = v;
            sum += v;
        }
        if (sum != request.totalCents()) {
            throw new SplitInputException("EXACT_SUM_MISMATCH", "Zbroj unesenih iznosa mora biti jednak ukupnom iznosu.");
        }
        return Share.zip(inputs, amounts);
    }
}
