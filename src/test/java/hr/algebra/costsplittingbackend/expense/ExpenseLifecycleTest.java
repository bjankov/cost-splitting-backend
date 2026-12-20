package hr.algebra.costsplittingbackend.expense;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.split.SplitEngine;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.rounding.PositionalRemainderRounding;
import hr.algebra.costsplittingbackend.split.strategy.EqualSplitStrategy;
import hr.algebra.costsplittingbackend.split.validation.ExactSumValidator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Composite, State i Prototype (Developer 3) - čisti unit testovi s pravim SplitEngineom. */
class ExpenseLifecycleTest {

    private static final UUID GROUP = new UUID(1, 1);
    private static final UUID ANA = new UUID(0, 1);
    private static final UUID IVO = new UUID(0, 2);
    private static final UUID MIA = new UUID(0, 3);

    private final SplitEngine engine = new SplitEngine(
            List.of(new EqualSplitStrategy(new PositionalRemainderRounding())), new ExactSumValidator());

    private static BillCategory bill() {
        return BillCategory.fromItems("Račun", List.of(
                new BillItem("Pizza", "Hrana", 900),
                new BillItem("Tjestenina", "Hrana", 800),
                new BillItem("Pivo", "Piće", 300),
                new BillItem("Napojnica", null, 100)));
    }

    private static Expense draft() {
        return Expense.draft(GROUP, ANA, "Večera", SplitMode.EQUAL, bill(),
                List.of(ShareInput.equalShare(ANA), ShareInput.equalShare(IVO), ShareInput.equalShare(MIA)));
    }

    // ------------------------------------------------------------------ Composite

    @Test
    void composite_totalsAndCountsAreRecursive() {
        BillCategory root = bill();
        assertEquals(2100, root.totalCents());
        assertEquals(4, root.itemCount());
        assertEquals(3, root.children().size());                  // Hrana, Piće, Napojnica (izravno)
        assertEquals(1700, root.children().get(0).totalCents());  // kategorija Hrana
    }

    @Test
    void composite_flattenKeepsAllItems() {
        assertEquals(4, draft().items().size());
    }

    // ------------------------------------------------------------------ State

    @Test
    void state_draftConfirmsAndSharesAreComputed() {
        Expense e = draft();
        assertEquals(ExpenseStatus.DRAFT, e.status());

        e.confirm(engine);

        assertEquals(ExpenseStatus.CONFIRMED, e.status());
        assertEquals(2100, e.shares().stream().mapToLong(Share::amountCents).sum());
        assertEquals(700, e.shares().get(0).amountCents());
    }

    @Test
    void state_cannotSettleDraft() {
        assertEquals("INVALID_EXPENSE_STATE", assertThrows(ApiException.class, () -> draft().settle()).getCode());
    }

    @Test
    void state_cannotConfirmTwice_orEditAfterConfirm() {
        Expense e = draft();
        e.confirm(engine);
        assertThrows(ApiException.class, () -> e.confirm(engine));
        assertThrows(ApiException.class, () -> e.rename("Drugi opis"));
    }

    @Test
    void state_fullLifecycleEndsSettledAndIsFinal() {
        Expense e = draft();
        e.confirm(engine);
        e.settle();
        assertEquals(ExpenseStatus.SETTLED, e.status());
        assertThrows(ApiException.class, e::settle);
        assertThrows(ApiException.class, () -> e.confirm(engine));
    }

    @Test
    void state_failedConfirmKeepsDraft() {
        Expense e = Expense.draft(GROUP, ANA, "Večera", SplitMode.EXACT, bill(),
                List.of(new ShareInput(ANA, 1), new ShareInput(IVO, 1)));
        // engine nema EXACT strategiju -> baca; prijelaz se ne smije dogoditi
        assertThrows(RuntimeException.class, () -> e.confirm(engine));
        assertEquals(ExpenseStatus.DRAFT, e.status());
    }

    @Test
    void state_rename_worksOnlyOnDraft() {
        Expense e = draft();
        e.rename("  Nova večera ");
        assertEquals("Nova večera", e.description());
    }

    // ------------------------------------------------------------------ Prototype

    @Test
    void prototype_copyOfConfirmedExpenseIsFreshDraftWithoutIdAndShares() {
        Expense original = draft();
        original.confirm(engine);

        Expense copy = original.copy();

        assertNotSame(original, copy);
        assertNull(copy.id());
        assertEquals(ExpenseStatus.DRAFT, copy.status());
        assertTrue(copy.shares().isEmpty());
        assertEquals("Večera (kopija)", copy.description());
        assertEquals(original.totalCents(), copy.totalCents());
        assertEquals(ExpenseStatus.CONFIRMED, original.status());
    }

    @Test
    void prototype_copyIsDeep_changingCopyTreeDoesNotTouchOriginal() {
        Expense original = draft();
        Expense copy = original.copy();

        assertNotSame(original.bill(), copy.bill());
        assertNotSame(original.bill().children().get(0), copy.bill().children().get(0));

        copy.bill().add(new BillItem("Desert", null, 500));

        assertEquals(2600, copy.totalCents());
        assertEquals(2100, original.totalCents());
    }

    // ------------------------------------------------------------------ validacije

    @Test
    void draftRequiresDescriptionAndItems() {
        assertThrows(ApiException.class, () -> Expense.draft(GROUP, ANA, " ", SplitMode.EQUAL, bill(),
                List.of(ShareInput.equalShare(ANA))));
        assertThrows(ApiException.class, () -> Expense.draft(GROUP, ANA, "x", SplitMode.EQUAL,
                new BillCategory("Račun"), List.of(ShareInput.equalShare(ANA))));
    }
}
