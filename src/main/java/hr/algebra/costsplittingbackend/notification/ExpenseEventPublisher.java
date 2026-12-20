package hr.algebra.costsplittingbackend.notification;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/*
 * OBRAZAC: Observer - SUBJECT (izvor događaja)                   [Developer 4 - Obavijesti]
 *
 * Drži popis promatrača i obavještava ih. Isti oblik kao Narudzba u vježbama: popis
 * pretplatnika + subscribe() / unsubscribe() + metoda koja ih sve pozove (publish()).
 * Poslovni kod (ExpenseService, SettlementFacade) zove samo publish(event) i ne zna tko sluša.
 * Vidi {@link ExpenseObserver} za cijelo objašnjenje obrasca.
 *
 * Zašto konkretna klasa, a ne sučelje + implementacija: postoji samo jedan način objave
 * događaja pa sučelje ne bi ništa donijelo (sučelje s jednom implementacijom "za svaki
 * slučaj" je simptom pattern-itisa). Test može napraviti običnu instancu s vlastitim
 * promatračima, a Mockito može mockati i konkretnu klasu.
 *
 * Obavještavanje je sinkrono, u istoj niti i istoj transakciji kao poslovna operacija.
 * Posljedica: ako se transakcija poništi, poništene su i in-app obavijesti (nema "duhova"),
 * ali spor promatrač usporava zahtjev. Greška jednog promatrača se hvata i logira, pa ne
 * ruši poslovnu operaciju ni ostale promatrače.
 *
 * Konstruktor prima SVE Spring beanove tipa ExpenseObserver i odmah ih pretplaćuje, pa ručni
 * poziv subscribe() nije potreban (ostaje za dinamičke pretplate i testove).
 * CopyOnWriteArrayList: siguran za istovremeno čitanje (publish) i izmjene (subscribe).
 */
@Component
public class ExpenseEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(ExpenseEventPublisher.class);

    private final CopyOnWriteArrayList<ExpenseObserver> observers = new CopyOnWriteArrayList<>();

    public ExpenseEventPublisher(List<ExpenseObserver> registered) {
        registered.forEach(this::subscribe);
    }

    public void subscribe(ExpenseObserver observer) {
        observers.addIfAbsent(observer);
    }

    public void unsubscribe(ExpenseObserver observer) {
        observers.remove(observer);
    }

    public void publish(ExpenseEvent event) {
        for (ExpenseObserver observer : observers) {
            try {
                observer.onEvent(event);
            } catch (RuntimeException e) {
                log.error("Promatrač {} nije obradio događaj {}", observer.getClass().getSimpleName(), event, e);
            }
        }
    }
}
