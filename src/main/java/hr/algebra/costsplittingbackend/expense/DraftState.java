package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.split.SplitCalculator;

/*
 * OBRAZAC: State - ConcreteState "SKICA"
 *
 * Skica je jedino stanje u kojem se trošak smije mijenjati. Potvrda je trenutak kad se
 * izračuna podjela (SplitCalculator = AuditingSplitCalculator -> SplitEngine -> Strategy),
 * udjeli se spreme u trošak i trošak prelazi u CONFIRMED. Ako izračun baci grešku (npr.
 * EXACT zbroj ne odgovara), prijelaz se NE događa i trošak ostaje skica.
 * Vidi {@link ExpenseState}.
 */
final class DraftState implements ExpenseState {

    static final DraftState INSTANCE = new DraftState();

    private DraftState() {}

    @Override public ExpenseStatus status() { return ExpenseStatus.DRAFT; }

    @Override
    public void confirm(Expense expense, SplitCalculator calculator) {
        expense.applyShares(calculator.calculate(expense.toSplitRequest()));
        expense.transitionTo(ConfirmedState.INSTANCE);
    }

    @Override
    public void settle(Expense expense) {
        throw StateErrors.illegal("Trošak se može podmiriti tek nakon potvrde.");
    }

    @Override
    public void ensureEditable() {
        // skica se smije mijenjati
    }
}
