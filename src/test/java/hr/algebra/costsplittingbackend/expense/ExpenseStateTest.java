package hr.algebra.costsplittingbackend.expense;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.split.SplitCalculator;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * UNIT test (Dev 3): obrazac State, svako konkretno stanje zasebno (DraftState, ConfirmedState, SettledState)
 * te ExpenseStates (status -> stanje) i StateErrors. Paket-privatne klase dostupne su jer je test u istom paketu.
 * Bez mockova: stanja nemaju vanjskih ovisnosti, a SplitCalculator je ručno napisana lambda.
 */
class ExpenseStateTest {

    private final UUID ana = UUID.randomUUID();
    private final SplitCalculator calculator = request -> List.of(new Share(ana, request.totalCents()));

    private Expense draft() {
        return Expense.draft(UUID.randomUUID(), ana, "Večera", SplitMode.EQUAL,
                BillCategory.fromItems("Račun", List.of(new BillItem("Pizza", null, 3000))), List.of(ShareInput.equalShare(ana)));
    }

    private static void assertIllegal(Runnable action) {
        ApiException e = assertThrows(ApiException.class, action::run);
        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals("INVALID_EXPENSE_STATE", e.getCode());
    }

    @Test
    void expenseStates_mapsEveryStatusToItsStateObject() {
        assertSame(DraftState.INSTANCE, ExpenseStates.of(ExpenseStatus.DRAFT));
        assertSame(ConfirmedState.INSTANCE, ExpenseStates.of(ExpenseStatus.CONFIRMED));
        assertSame(SettledState.INSTANCE, ExpenseStates.of(ExpenseStatus.SETTLED));
        assertEquals(ExpenseStatus.DRAFT, DraftState.INSTANCE.status());
        assertEquals(ExpenseStatus.CONFIRMED, ConfirmedState.INSTANCE.status());
        assertEquals(ExpenseStatus.SETTLED, SettledState.INSTANCE.status());
    }

    @Test
    void draftState_confirmCalculatesSharesAndMovesToConfirmed() {
        Expense e = draft();

        DraftState.INSTANCE.confirm(e, calculator);

        assertEquals(ExpenseStatus.CONFIRMED, e.status());
        assertEquals(List.of(new Share(ana, 3000)), e.shares());
    }

    @Test
    void draftState_cannotSettleButIsEditable() {
        Expense e = draft();

        assertIllegal(() -> DraftState.INSTANCE.settle(e));
        DraftState.INSTANCE.ensureEditable();
    }

    @Test
    void draftState_failedCalculationKeepsDraft() {
        Expense e = draft();

        assertThrows(IllegalStateException.class, () -> DraftState.INSTANCE.confirm(e, request -> {
            throw new IllegalStateException("izračun nije uspio");
        }));

        assertEquals(ExpenseStatus.DRAFT, e.status());
        assertTrue(e.shares().isEmpty());
    }

    @Test
    void confirmedState_settleMovesToSettled_otherActionsAreIllegal() {
        Expense e = draft();
        e.confirm(calculator);

        assertIllegal(() -> ConfirmedState.INSTANCE.confirm(e, calculator));
        assertIllegal(ConfirmedState.INSTANCE::ensureEditable);
        ConfirmedState.INSTANCE.settle(e);

        assertEquals(ExpenseStatus.SETTLED, e.status());
    }

    @Test
    void settledState_isFinal() {
        Expense e = draft();

        assertIllegal(() -> SettledState.INSTANCE.confirm(e, calculator));
        assertIllegal(() -> SettledState.INSTANCE.settle(e));
        assertIllegal(SettledState.INSTANCE::ensureEditable);
    }

    @Test
    void stateErrors_is409WithFixedCode() {
        ApiException e = StateErrors.illegal("poruka");

        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals("INVALID_EXPENSE_STATE", e.getCode());
        assertEquals("poruka", e.getMessage());
    }
}
