package hr.algebra.costsplittingbackend.expense;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.AbstractIntegrationTest;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.group.GroupRepository;
import hr.algebra.costsplittingbackend.split.SplitCalculator;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.user.User;
import hr.algebra.costsplittingbackend.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * INTEGRACIJSKI test (Dev 3): ExpenseRepository nad pravim PostgreSQL-om, bez mockova.
 * Provjerava cijeli put: domenski objekt -> tablice (expenses, expense_items, expense_shares) -> natrag u
 * domenski objekt, uključujući Composite stablo i State.
 */
class ExpenseRepositoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired private ExpenseRepository expenses;
    @Autowired private GroupRepository groups;
    @Autowired private UserRepository users;

    private UUID ana;
    private UUID ivo;
    private UUID groupId;

    /** Jednostavna podjela za test: jednake cijele vrijednosti (bez preostalih centi). */
    private final SplitCalculator equalCalculator = request -> request.inputs().stream()
            .map(i -> new Share(i.participantId(), request.totalCents() / request.inputs().size())).toList();

    @BeforeEach
    void createUsersAndGroup() {
        ana = users.save(User.withPassword("ana@example.com", null, "H", "Ana")).getId();
        ivo = users.save(User.withPassword("ivo@example.com", null, "H", "Ivo")).getId();
        groupId = groups.create("Put", ana);
        groups.addMember(groupId, ivo);
    }

    private Expense draft(String description) {
        BillCategory bill = BillCategory.fromItems("Račun", List.of(
                new BillItem("Pizza", "Hrana", 3000), new BillItem("Tjestenina", "Hrana", 1000), new BillItem("Pivo", null, 2000)));
        return Expense.draft(groupId, ana, description, SplitMode.EQUAL, bill,
                List.of(ShareInput.equalShare(ana), ShareInput.equalShare(ivo)));
    }

    @Test
    void insertAssignsIdAndFindByIdRebuildsTheCompositeTree() {
        Expense saved = draft("Večera");

        expenses.insert(saved);
        Expense loaded = expenses.findById(saved.id()).orElseThrow();

        assertNotNull(saved.id());
        assertEquals("Večera", loaded.description());
        assertEquals(ExpenseStatus.DRAFT, loaded.status());
        assertEquals(SplitMode.EQUAL, loaded.splitMode());
        assertEquals(6000, loaded.totalCents());
        assertEquals(2, loaded.bill().children().size());                       // kategorija Hrana + stavka Pivo
        assertEquals(4000, loaded.bill().children().get(0).totalCents());
        assertEquals(List.of(ana, ivo), loaded.inputs().stream().map(ShareInput::participantId).toList());
        assertTrue(loaded.shares().isEmpty());                                 // udjeli se računaju tek pri potvrdi
        assertEquals(ana, loaded.payerId());
        assertEquals(groupId, loaded.groupId());
        assertNotNull(loaded.createdAt());
    }

    @Test
    void updatePersistsStateChangeAndCalculatedShares() {
        Expense e = draft("Večera");
        expenses.insert(e);

        e.confirm(equalCalculator);
        expenses.update(e);

        Expense loaded = expenses.findById(e.id()).orElseThrow();
        assertEquals(ExpenseStatus.CONFIRMED, loaded.status());
        assertEquals(List.of(new Share(ana, 3000), new Share(ivo, 3000)), loaded.shares());
    }

    @Test
    void updatePersistsRenameAndSettle() {
        Expense e = draft("Staro");
        expenses.insert(e);
        e.rename("Novo");
        expenses.update(e);
        e.confirm(equalCalculator);
        e.settle();
        expenses.update(e);

        Expense loaded = expenses.findById(e.id()).orElseThrow();
        assertEquals("Novo", loaded.description());
        assertEquals(ExpenseStatus.SETTLED, loaded.status());
    }

    @Test
    void findByGroup_returnsOnlyThatGroupsExpenses() {
        UUID otherGroup = groups.create("Druga", ana);
        expenses.insert(draft("Prvi"));
        expenses.insert(draft("Drugi"));
        Expense foreign = Expense.draft(otherGroup, ana, "Tuđi", SplitMode.EQUAL,
                BillCategory.fromItems("Račun", List.of(new BillItem("a", null, 100))), List.of(ShareInput.equalShare(ana)));
        expenses.insert(foreign);

        assertEquals(2, expenses.findByGroup(groupId).size());
        assertEquals(1, expenses.findByGroup(otherGroup).size());
    }

    @Test
    void findById_unknownIdIsEmpty() {
        assertTrue(expenses.findById(UUID.randomUUID()).isEmpty());
    }

    @Test
    void copyCanBeSavedAsIndependentDraft() {
        Expense original = draft("Večera");
        expenses.insert(original);
        original.confirm(equalCalculator);
        expenses.update(original);

        Expense copy = original.copy();
        expenses.insert(copy);

        Expense loadedCopy = expenses.findById(copy.id()).orElseThrow();
        assertNotEquals(original.id(), copy.id());
        assertEquals(ExpenseStatus.DRAFT, loadedCopy.status());
        assertEquals("Večera (kopija)", loadedCopy.description());
        assertEquals(6000, loadedCopy.totalCents());
        assertEquals(ExpenseStatus.CONFIRMED, expenses.findById(original.id()).orElseThrow().status());
    }
}
