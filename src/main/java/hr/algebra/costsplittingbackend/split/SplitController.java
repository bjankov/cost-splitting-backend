package hr.algebra.costsplittingbackend.split;

import hr.algebra.costsplittingbackend.split.dto.SplitCalculateRequest;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*
 * REST ulaz u modul podjele (Developer 2 - Split): "kalkulator podjele" bez spremanja u bazu.
 * Služi frontend kalkulatoru i kao živa demonstracija Builder + Decorator + Strategy lanca:
 *
 *   JSON -> SplitRequest.builder() [Builder] -> SplitCalculator (= AuditingSplitCalculator
 *   [Decorator]) -> SplitEngine -> odabrana SplitStrategy [Strategy] -> List<Share>
 *
 * Controller ovisi o sučelju SplitCalculator (SOLID - D), ne o SplitEngineu. Greške
 * (SplitInputException) pretvara postojeći SplitExceptionHandler u 400.
 */
@RestController
@RequestMapping("/api/split")
public class SplitController {

    private final SplitCalculator calculator;

    public SplitController(SplitCalculator calculator) {
        this.calculator = calculator;
    }

    @PostMapping("/calculate")
    public List<Share> calculate(@Valid @RequestBody SplitCalculateRequest request) {
        SplitRequest.Builder builder = SplitRequest.builder()
                .totalCents(request.totalCents())
                .mode(request.mode());
        request.participants().forEach(p -> builder.participant(p.id(), p.value()));
        return calculator.calculate(builder.build());
    }
}
