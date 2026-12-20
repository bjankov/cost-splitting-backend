package hr.algebra.costsplittingbackend.split;

import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/*
 * ======================================================================================
 * OBRAZAC: Decorator (Structural)                                  [Developer 2 - Split]
 * ======================================================================================
 *
 * PROBLEM
 *   Želimo bilježiti svaku podjelu (način, iznos, broj sudionika, trajanje, neuspjeh) i
 *   brojati pozive, ali SplitEngine ne smije znati za logiranje (Single Responsibility),
 *   a ne želimo ni kopirati logiranje u svakog klijenta (controller, ExpenseService...).
 *
 * ZAŠTO BAŠ DECORATOR
 *   Decorator ima ISTO sučelje kao ono što omata (SplitCalculator) i drži referencu na
 *   omatani objekt. Poziv prosljeđuje dalje i oko njega dodaje ponašanje. Klijenti i
 *   dalje ovise samo o SplitCalculator, pa ne vide razliku, a SplitEngine ostaje netaknut.
 *   Nasljeđivanje (podklasa SplitEnginea) bi bilo kruće: ne bi se moglo kombinirati s
 *   drugim "omotačima" (npr. kasnije cache ili metrike).
 *
 * KAKO RADI
 *   - @Primary: kad bilo koja klasa traži SplitCalculator, Spring joj daje OVAJ decorator.
 *   - @Qualifier("splitEngine"): unutra ubrizgavamo pravi engine (bean imena "splitEngine"),
 *     što sprječava da decorator omota samog sebe.
 *   - calculate(): izmjeri vrijeme -> delegate.calculate(request) -> zabilježi -> vrati
 *     NEPROMIJENJEN rezultat (ili ponovno baci istu iznimku).
 *   Lanac poziva:  ExpenseService -> AuditingSplitCalculator -> SplitEngine -> Strategy
 *
 * ULOGE:  Component = SplitCalculator | ConcreteComponent = SplitEngine
 *         Decorator/ConcreteDecorator = ova klasa
 */
@Primary
@Component
public class AuditingSplitCalculator implements SplitCalculator {

    private static final Logger log = LoggerFactory.getLogger(AuditingSplitCalculator.class);

    private final SplitCalculator delegate;
    private final AtomicLong successful = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();

    public AuditingSplitCalculator(@Qualifier("splitEngine") SplitCalculator delegate) {
        this.delegate = delegate;
    }

    @Override
    public List<Share> calculate(SplitRequest request) {
        long start = System.nanoTime();
        try {
            List<Share> shares = delegate.calculate(request);
            successful.incrementAndGet();
            log.info("Podjela OK: mode={}, total={} centi, sudionika={}, trajanje={} µs",
                    request.mode(), request.totalCents(), request.inputs().size(),
                    (System.nanoTime() - start) / 1_000);
            return shares;
        } catch (RuntimeException e) {
            failed.incrementAndGet();
            log.warn("Podjela neuspjela: mode={}, total={} centi, razlog={}",
                    request.mode(), request.totalCents(), e.getMessage());
            throw e;
        }
    }

    public long successfulCalculations() { return successful.get(); }

    public long failedCalculations() { return failed.get(); }
}
