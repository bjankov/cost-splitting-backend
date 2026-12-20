package hr.algebra.costsplittingbackend.expense.bill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 * OBRAZAC: Composite - ČVOR (Composite)                           [Developer 3 - Troškovi]
 * OBRAZAC: Prototype - duboka kopija stabla
 *
 * Čvor koji drži djecu (druge čvorove ili stavke). Korijen računa je također BillCategory.
 * Vidi {@link BillComponent} za objašnjenje oba obrasca.
 *
 * Composite:  totalCents() i itemCount() zbrajaju djecu REKURZIVNO; klijent ne zna je li
 *             dijete list ili čvor.
 * Prototype:  copy() kopira čvor i REKURZIVNO svu djecu (child.copy()), pa kopija i
 *             original ne dijele nijedan promjenjivi objekt. Zato izmjena kopije
 *             (npr. dodavanje stavke) nikad ne mijenja original.
 */
public final class BillCategory implements BillComponent {

    private final String name;
    private final List<BillComponent> children = new ArrayList<>();

    public BillCategory(String name) {
        this.name = name;
    }

    public BillCategory add(BillComponent child) {
        children.add(child);
        return this;
    }

    /**
     * Gradi stablo iz ravne liste stavki: stavke s kategorijom idu pod čvor te kategorije
     * (redoslijed prvog pojavljivanja), stavke bez kategorije izravno pod korijen.
     */
    public static BillCategory fromItems(String rootName, List<BillItem> items) {
        BillCategory root = new BillCategory(rootName);
        Map<String, BillCategory> categories = new LinkedHashMap<>();
        for (BillItem item : items) {
            String category = item.category();
            if (category == null || category.isBlank()) {
                root.add(item);
            } else {
                BillCategory node = categories.get(category);
                if (node == null) {
                    node = new BillCategory(category);
                    categories.put(category, node);
                    root.add(node);
                }
                node.add(item);
            }
        }
        return root;
    }

    @Override public String name() { return name; }

    @Override
    public long totalCents() {
        long sum = 0;
        for (BillComponent child : children) {
            sum = Math.addExact(sum, child.totalCents());
        }
        return sum;
    }

    @Override
    public int itemCount() {
        int count = 0;
        for (BillComponent child : children) {
            count += child.itemCount();
        }
        return count;
    }

    @Override
    public List<BillComponent> children() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void collectItems(List<BillItem> out) {
        for (BillComponent child : children) {
            child.collectItems(out);
        }
    }

    @Override
    public BillCategory copy() {
        BillCategory clone = new BillCategory(name);
        for (BillComponent child : children) {
            clone.children.add(child.copy());
        }
        return clone;
    }
}
