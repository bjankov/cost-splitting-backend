package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.split.SplitCalculator;

/*
 * OBRAZAC: State - ConcreteState "POTVRĐEN"
 *
 * Udjeli su izračunati i ulaze u salda grupe (modul settlement). Trošak se više ne smije
 * mijenjati (promjena bi poništila saldo koji su već vidjeli drugi korisnici), a jedini
 * dopušteni prijelaz je podmirenje. Vidi {@link ExpenseState}.
 */
final class ConfirmedState implements ExpenseState {

    static final ConfirmedState INSTANCE = new ConfirmedState();

    private ConfirmedState() {}

    @Override public ExpenseStatus status() { return ExpenseStatus.CONFIRMED; }

    @Override
    public void confirm(Expense expense, SplitCalculator calculator) {
        throw StateErrors.illegal("Trošak je već potvrđen.");
    }

    @Override
    public void settle(Expense expense) {
        expense.transitionTo(SettledState.INSTANCE);
    }

    @Override
    public void ensureEditable() {
        throw StateErrors.illegal("Potvrđeni trošak se ne može mijenjati.");
    }
}
