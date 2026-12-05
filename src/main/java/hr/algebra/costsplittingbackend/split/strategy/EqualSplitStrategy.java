package hr.algebra.costsplittingbackend.split.strategy;

import java.util.Arrays;
import java.util.List;

import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import hr.algebra.costsplittingbackend.split.rounding.RoundingPolicy;
import org.springframework.stereotype.Component;

/** Jednaka podjela = raspodjela s težinom 1 za svakoga. Vrijednosti u {@link ShareInput} se ignoriraju. */
@Component
public class EqualSplitStrategy implements SplitStrategy {

    private final RoundingPolicy rounding; // SOLID - D: ovisi o apstrakciji, ubrizgava je Spring

    public EqualSplitStrategy(RoundingPolicy rounding) {
        this.rounding = rounding;
    }

    @Override
    public SplitMode mode() { return SplitMode.EQUAL; }

    @Override
    public List<Share> split(SplitRequest request) {
        long[] weights = new long[request.inputs().size()];
        Arrays.fill(weights, 1);
        return Share.zip(request.inputs(), rounding.allocate(request.totalCents(), weights));
    }
}
