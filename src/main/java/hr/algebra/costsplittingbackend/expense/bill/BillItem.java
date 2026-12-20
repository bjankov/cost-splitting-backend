package hr.algebra.costsplittingbackend.expense.bill;

import java.util.List;

/*
 * OBRAZAC: Composite - LIST (Leaf)                                [Developer 3 - Troškovi]
 *
 * Jedna stavka računa (npr. "Margherita", 950 centi, kategorija "Hrana"). List nema djece,
 * pa je children() prazan, a totalCents() je njezin vlastiti iznos. Nepromjenjiva je, pa je
 * copy() siguran i jednostavan. Vidi {@link BillComponent} za objašnjenje obrasca.
 *
 * category je samo oznaka za (de)serijalizaciju stabla; null znači "izravno pod računom".
 */
public final class BillItem implements BillComponent {

    private final String name;
    private final String category;
    private final long amountCents;

    public BillItem(String name, String category, long amountCents) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Naziv stavke je obavezan.");
        }
        if (amountCents <= 0) {
            throw new IllegalArgumentException("Iznos stavke mora biti veći od nule.");
        }
        this.name = name;
        this.category = category;
        this.amountCents = amountCents;
    }

    @Override public String name() { return name; }

    public String category() { return category; }

    @Override public long totalCents() { return amountCents; }

    @Override public int itemCount() { return 1; }

    @Override public List<BillComponent> children() { return List.of(); }

    @Override
    public void collectItems(List<BillItem> out) {
        out.add(this);
    }

    @Override
    public BillItem copy() {
        return new BillItem(name, category, amountCents);
    }
}
