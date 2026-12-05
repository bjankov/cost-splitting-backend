package hr.algebra.costsplittingbackend.split.validation;

import java.util.List;

import hr.algebra.costsplittingbackend.split.validation.SumValidator;
import hr.algebra.costsplittingbackend.split.exception.ConsistencyError;
import hr.algebra.costsplittingbackend.split.model.Share;
import org.springframework.stereotype.Component;

@Component
public class ExactSumValidator implements SumValidator {

    @Override
    public void validate(long totalCents, List<Share> shares) {
        long sum = 0;
        for (Share s : shares) {
            sum += s.amountCents();
        }
        if (sum != totalCents) {
            throw new ConsistencyError(totalCents, sum);
        }
    }
}
