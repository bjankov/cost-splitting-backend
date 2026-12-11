package hr.algebra.costsplittingbackend.expense;

/*
 * Status troška kako se sprema u bazu (stupac expenses.status) i šalje frontendu.
 * Ponašanje po statusu NIJE ovdje (to je obrazac State, vidi {@link ExpenseState});
 * enum je samo trajni, serijalizabilni naziv stanja.
 */
public enum ExpenseStatus { DRAFT, CONFIRMED, SETTLED }
