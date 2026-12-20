package hr.algebra.costsplittingbackend.expense;

/*
 * Pomoćna klasa za State obrazac (Developer 3): pretvara trajni naziv statusa iz baze
 * u objekt stanja. Zašto switch ovdje, a ne u svakoj metodi Expensea: to je JEDINO mjesto
 * gdje se status mapira; ponašanje je u klasama stanja. Switch izraz nad enumom bez
 * "default" grane znači da kompajler javlja grešku ako se doda novi status a ovdje ga nema.
 */
final class ExpenseStates {

    private ExpenseStates() {}

    static ExpenseState of(ExpenseStatus status) {
        return switch (status) {
            case DRAFT -> DraftState.INSTANCE;
            case CONFIRMED -> ConfirmedState.INSTANCE;
            case SETTLED -> SettledState.INSTANCE;
        };
    }
}
