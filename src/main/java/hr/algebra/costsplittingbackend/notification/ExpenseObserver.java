package hr.algebra.costsplittingbackend.notification;

/*
 * ======================================================================================
 * OBRAZAC: Observer (Behavioral)  -  sučelje promatrača          [Developer 4 - Obavijesti]
 * ======================================================================================
 *
 * PROBLEM
 *   Kad se trošak potvrdi, treba obavijestiti članove grupe, zapisati audit, a sutra možda
 *   i poslati webhook ili osvježiti statistiku. Kad bi ExpenseService sam pozivao svaku od
 *   tih stvari, znao bi za sve njih i morao bi se mijenjati uz svaku novu (jaka povezanost,
 *   kršenje Open/Closed).
 *
 * ZAŠTO BAŠ OBSERVER
 *   Izvor događaja (Subject) samo "objavi" što se dogodilo, a zainteresirani objekti
 *   (Observeri) se sami pretplate. Subject ne zna ni koliko ih je ni što rade. Dodavanje
 *   novog promatrača = nova @Component klasa koja implementira ovo sučelje; nijedna
 *   postojeća klasa se ne mijenja.
 *
 * KAKO RADI
 *   1. Svaki promatrač je @Component koji implementira ExpenseObserver.
 *   2. ExpenseEventPublisher dobije List<ExpenseObserver> od Springa i pretplati ih.
 *   3. ExpenseService zove publisher.publish(event).
 *   4. Publisher redom zove onEvent(event) svakog promatrača. Greška jednog NE smije
 *      srušiti poslovnu operaciju ni ostale promatrače (hvata se i logira).
 *   Promatrači: NotificationObserver (obavijesti članovima), AuditLogObserver (log).
 *
 * ULOGE:  Observer = ovo sučelje | ConcreteObserver = NotificationObserver, AuditLogObserver
 *         Subject = ExpenseEventPublisher (jedna konkretna klasa, kao Narudzba u vježbama)
 */
public interface ExpenseObserver {

    void onEvent(ExpenseEvent event);
}
