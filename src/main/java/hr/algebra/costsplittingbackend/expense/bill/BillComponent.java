package hr.algebra.costsplittingbackend.expense.bill;

import hr.algebra.costsplittingbackend.common.Prototype;
import java.util.List;

/*
 * ======================================================================================
 * OBRAZAC: Composite (Structural)  -  zajednička komponenta       [Developer 3 - Troškovi]
 * ======================================================================================
 *
 * PROBLEM
 *   Račun iz restorana ima stavke (pizza, pivo), a stavke se grupiraju u kategorije
 *   (Hrana, Piće). Ukupni iznos računa, kategorije i pojedinačne stavke treba izračunati
 *   i prikazati ISTIM kodom, bez da svaki pozivatelj razlikuje "je li ovo stavka ili
 *   kategorija" kroz if (instanceof ...) i ručne petlje.
 *
 * ZAŠTO BAŠ COMPOSITE
 *   Composite omogućuje da se pojedinačni objekt (list: {@link BillItem}) i skup objekata
 *   (čvor: {@link BillCategory}) tretiraju JEDNAKO kroz isto sučelje. totalCents() lista
 *   vraća svoj iznos, a čvora zbroj svoje djece, rekurzivno, do bilo koje dubine.
 *
 * KAKO RADI
 *   Račun (korijen BillCategory) -> kategorije (BillCategory) -> stavke (BillItem).
 *   Stablo se gradi iz ravne tablice expense_items (stupac category) u
 *   {@link BillCategory#fromItems}. Pozivatelj samo pita root.totalCents().
 *
 * ULOGE:  Component = ovo sučelje | Leaf = BillItem | Composite = BillCategory
 *         Client = Expense, ExpenseDtos (crtanje stabla za frontend)
 *
 * Komponenta je i {@link Prototype}: stablo se može duboko kopirati (obrazac Prototype).
 */
public interface BillComponent extends Prototype<BillComponent> {

    String name();

    /** Za list: iznos stavke. Za čvor: zbroj iznosa cijelog podstabla. */
    long totalCents();

    /** Broj stavki (listova) u podstablu. */
    int itemCount();

    /** Prazna lista za list. */
    List<BillComponent> children();

    /** Skuplja sve listove podstabla redom (potrebno za spremanje u ravnu tablicu). */
    void collectItems(List<BillItem> out);
}
