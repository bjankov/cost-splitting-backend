package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.split.SplitCalculator;

/*
 * OBRAZAC: State - ConcreteState "PODMIREN"                       [Developer 3 - Troškovi]
 *
 * Konačno stanje: nijedna operacija nije dopuštena, a trošak više ne ulazi u salda.
 * Vidi {@link ExpenseState}.
 */
final class SettledState implements ExpenseState {

    static final SettledState INSTANCE = new SettledState();

    private SettledState() {}

    @Override public ExpenseStatus status() { return ExpenseStatus.SETTLED; }

    @Override
    public void confirm(Expense expense, SplitCalculator calculator) {
        throw StateErrors.illegal("Podmireni trošak se ne može ponovno potvrditi.");
    }

    @Override
    public void settle(Expense expense) {
        throw StateErrors.illegal("Trošak je već podmiren.");
    }

    @Override
    public void ensureEditable() {
        throw StateErrors.illegal("Podmireni trošak se ne može mijenjati.");
    }
}
