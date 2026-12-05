package hr.algebra.costsplittingbackend.split.strategy;

import java.util.List;

import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import hr.algebra.costsplittingbackend.split.rounding.RoundingPolicy;
import hr.algebra.costsplittingbackend.split.strategy.SplitStrategy;
import org.springframework.stereotype.Component;

/** Podjela po težinama (omjerima). Svaka težina mora biti veća od nule. */
@Component
public class RatioSplitStrategy implements SplitStrategy {

    private final RoundingPolicy rounding; // SOLID - D

    public RatioSplitStrategy(RoundingPolicy rounding) {
        this.rounding = rounding;
    }

    @Override
    public SplitMode mode() { return SplitMode.RATIO; }

    @Override
    public List<Share> split(SplitRequest request) {
        List<ShareInput> inputs = request.inputs();
        long[] weights = new long[inputs.size()];
        for (int i = 0; i < weights.length; i++) {
            if (inputs.get(i).value() <= 0) {
                throw new SplitInputException("INVALID_WEIGHT", "Težina mora biti veća od nule.");
            }
            weights[i] = inputs.get(i).value();
        }
        return Share.zip(inputs, rounding.allocate(request.totalCents(), weights));
    }
}
