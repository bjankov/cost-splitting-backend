package hr.algebra.costsplittingbackend.common;

/*
 * ======================================================================================
 * UGOVOR ZA OBRAZAC: Prototype (Creational)  --  koristi ga modul "expense"
 * ======================================================================================
 *
 * ŠTO JE: Zajedničko sučelje za objekte koji se znaju sami duboko kopirati.
 *
 * PROBLEM: Korisnik želi "ponoviti" postojeći trošak (npr. mjesečna najamnina). Ručno
 *   kreiranje novog Expense objekta znači da pozivatelj mora znati SVA polja i sve
 *   ugniježđene objekte (stavke računa, kategorije...). Kad se model promijeni, svaki
 *   pozivatelj bi se morao mijenjati.
 *
 * ZAŠTO BAŠ PROTOTYPE: Objekt najbolje zna kako se kopira. Pozivatelj samo kaže
 *   {@code original.copy()}, a klasa sama osigurava DUBOKU kopiju (kopija i original ne
 *   dijele promjenjive dijelove) i resetira ono što kopija ne smije naslijediti
 *   (id, status, izračunati udjeli).
 *
 * KAKO RADI: Expense, BillCategory i BillItem implementiraju ovo sučelje. Expense.copy()
 *   poziva bill.copy(), a BillCategory.copy() rekurzivno kopira svoju djecu.
 *   Zašto vlastito sučelje, a ne java.lang.Cloneable: Cloneable je u Javi poznato loš
 *   dizajn (plitka kopija, Object.clone() je protected i baca checked exception).
 */
public interface Prototype<T> {

    /** @return duboka kopija; promjena kopije nikad ne smije promijeniti original. */
    T copy();
}
