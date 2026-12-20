package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.split.SplitCalculator;

/*
 * ======================================================================================
 * OBRAZAC: State (Behavioral)  -  sučelje stanja                  [Developer 3 - Troškovi]
 * ======================================================================================
 *
 * PROBLEM
 *   Trošak ima životni ciklus DRAFT -> CONFIRMED -> SETTLED, i što smijemo raditi ovisi o
 *   stanju: uređivati se smije samo skica; potvrditi se smije samo skica; podmiriti se smije
 *   samo potvrđen trošak. Rješenje s poljem "status" i if/switch u svakoj metodi značilo bi
 *   da se ista pravila ponavljaju na više mjesta i da se lako zaboravi jedan slučaj.
 *
 * ZAŠTO BAŠ STATE
 *   Svako stanje je zasebna klasa koja zna što je dopušteno U TOM STANJU i u koje stanje se
 *   prelazi. Expense (Context) samo delegira: expense.confirm() -> state.confirm(...).
 *   Nedopušten prijelaz je nemoguć "po konstrukciji": ConfirmedState.confirm() jednostavno
 *   baca grešku. Novo stanje (npr. CANCELLED) = nova klasa, bez diranja postojećih.
 *
 * KAKO RADI
 *   DraftState     --confirm()--> ConfirmedState  (tu se računa podjela)
 *   ConfirmedState --settle()-->  SettledState
 *   SettledState   -- konačno stanje, sve baca grešku
 *   Prijelaz radi samo stanje, kroz paket-privatni Expense.transitionTo(...). Izvana se
 *   stanje ne može postaviti, pa se ne može preskočiti pravila.
 *   Stanja nemaju vlastitih podataka, pa su singletoni (INSTANCE) i dijele se među svim
 *   troškovima. Pri učitavanju iz baze status se pretvara u stanje u {@link ExpenseStates}.
 *
 * ULOGE:  State = ovo sučelje | ConcreteState = Draft/Confirmed/SettledState
 *         Context = Expense
 */
public interface ExpenseState {

    ExpenseStatus status();

    /** Potvrda troška: izračuna podjelu i prijeđe u CONFIRMED. */
    void confirm(Expense expense, SplitCalculator calculator);

    /** Podmirenje troška: prijelaz u SETTLED. */
    void settle(Expense expense);

    /** Baca grešku ako se trošak u ovom stanju ne smije mijenjati. */
    void ensureEditable();
}
