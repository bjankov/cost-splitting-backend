package hr.algebra.costsplittingbackend.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Observer - ConcreteObserver #2 (audit)                [Developer 4 - Obavijesti]
 *
 * Najjednostavniji mogući promatrač: zapisuje događaj u log. Postoji i da pokaže poantu
 * obrasca: dodan je BEZ ikakve izmjene ExpenseServicea ni publishera, samo kao nova
 * @Component klasa koju je publisher automatski pronašao.
 */
@Component
public class AuditLogObserver implements ExpenseObserver {

    private static final Logger log = LoggerFactory.getLogger(AuditLogObserver.class);

    @Override
    public void onEvent(ExpenseEvent event) {
        log.info("AUDIT: {} trošak={} grupa={} korisnik={}", event.type(), event.expenseId(),
                event.groupId(), event.actorId());
    }
}
