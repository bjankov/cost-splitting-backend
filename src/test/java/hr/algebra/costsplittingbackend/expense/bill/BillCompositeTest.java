package hr.algebra.costsplittingbackend.expense.bill;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** UNIT test (Dev 3): Composite (BillComponent, BillCategory, BillItem) i Prototype (copy), rubni slučajevi. Bez mockova. */
class BillCompositeTest {

    @Test
    void item_rejectsBlankNameAndNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> new BillItem(" ", null, 100));
        assertThrows(IllegalArgumentException.class, () -> new BillItem(null, null, 100));
        assertThrows(IllegalArgumentException.class, () -> new BillItem("Pizza", null, 0));
        assertThrows(IllegalArgumentException.class, () -> new BillItem("Pizza", null, -5));
    }

    @Test
    void item_isALeaf() {
        BillItem item = new BillItem("Pizza", "Hrana", 900);

        assertEquals(900, item.totalCents());
        assertEquals(1, item.itemCount());
        assertTrue(item.children().isEmpty());
        assertEquals("Hrana", item.category());
        assertEquals("Pizza", item.name());
    }

    @Test
    void category_sumsAndCountsRecursively() {
        BillCategory root = new BillCategory("Račun")
                .add(new BillCategory("Hrana").add(new BillItem("Pizza", null, 900)).add(new BillItem("Tjestenina", null, 800)))
                .add(new BillItem("Pivo", null, 300));

        assertEquals(2000, root.totalCents());
        assertEquals(3, root.itemCount());
        assertEquals(2, root.children().size());
        assertEquals("Račun", root.name());
    }

    @Test
    void emptyCategoryHasZeroTotal() {
        assertEquals(0, new BillCategory("Prazno").totalCents());
        assertEquals(0, new BillCategory("Prazno").itemCount());
    }

    @Test
    void childrenViewIsUnmodifiable() {
        BillCategory root = new BillCategory("Račun").add(new BillItem("Pizza", null, 900));

        assertThrows(UnsupportedOperationException.class, () -> root.children().clear());
    }

    @Test
    void fromItems_groupsByCategoryKeepingFirstAppearanceOrder_andBlankCategoryGoesUnderRoot() {
        BillCategory root = BillCategory.fromItems("Račun", List.of(
                new BillItem("Pizza", "Hrana", 900),
                new BillItem("Pivo", "Piće", 300),
                new BillItem("Tjestenina", "Hrana", 800),
                new BillItem("Napojnica", "  ", 100),
                new BillItem("Parking", null, 50)));

        assertEquals(4, root.children().size());
        assertEquals("Hrana", root.children().get(0).name());
        assertEquals(1700, root.children().get(0).totalCents());
        assertEquals("Piće", root.children().get(1).name());
        assertEquals("Napojnica", root.children().get(2).name());
        assertEquals("Parking", root.children().get(3).name());
        assertEquals(2150, root.totalCents());
    }

    @Test
    void collectItems_returnsLeavesInTreeOrder() {
        BillCategory root = BillCategory.fromItems("Račun", List.of(
                new BillItem("Pizza", "Hrana", 900), new BillItem("Pivo", "Piće", 300), new BillItem("Tjestenina", "Hrana", 800)));
        List<BillItem> out = new ArrayList<>();

        root.collectItems(out);

        assertEquals(List.of("Pizza", "Tjestenina", "Pivo"), out.stream().map(BillItem::name).toList());
    }

    @Test
    void copy_isDeepSoChangingTheCopyLeavesTheOriginalUntouched() {
        BillCategory original = new BillCategory("Račun").add(new BillCategory("Hrana").add(new BillItem("Pizza", null, 900)));

        BillCategory copy = original.copy();
        ((BillCategory) copy.children().get(0)).add(new BillItem("Desert", null, 500));

        assertNotSame(original, copy);
        assertNotSame(original.children().get(0), copy.children().get(0));
        assertEquals(900, original.totalCents());
        assertEquals(1400, copy.totalCents());
    }

    @Test
    void itemCopy_isEqualButSeparateObject() {
        BillItem item = new BillItem("Pizza", "Hrana", 900);

        BillItem copy = item.copy();

        assertNotSame(item, copy);
        assertEquals(item.name(), copy.name());
        assertEquals(item.category(), copy.category());
        assertEquals(item.totalCents(), copy.totalCents());
    }
}
