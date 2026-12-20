package hr.algebra.costsplittingbackend.expense;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.expense.ExpenseDtos.CreateExpenseRequest;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.group.GroupMember;
import hr.algebra.costsplittingbackend.group.GroupService;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import hr.algebra.costsplittingbackend.notification.ExpenseEventPublisher;
import hr.algebra.costsplittingbackend.split.SplitCalculator;
import hr.algebra.costsplittingbackend.split.exception.SplitInputException;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.model.SplitRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

/**
 * UNIT test (Dev 3): ExpenseService. MOCKAJU se SVI susjedni slojevi: repozitorij, GroupService (autorizacija),
 * SplitCalculator (podjela) i ExpenseEventPublisher (Observer). Provjerava se samo orkestracija i pravila servisa;
 * State i Composite pravila stvarna su (Expense je domenski objekt, ne sloj).
 */
class ExpenseServiceTest {

    private final ExpenseRepository expenses = mock(ExpenseRepository.class);
    private final GroupService groups = mock(GroupService.class);
    private final SplitCalculator calculator = mock(SplitCalculator.class);
    private final ExpenseEventPublisher events = mock(ExpenseEventPublisher.class);
    private final ExpenseService service = new ExpenseService(expenses, groups, calculator, events);

    private final UUID groupId = UUID.randomUUID();
    private final UUID ana = UUID.randomUUID();
    private final UUID ivo = UUID.randomUUID();
    private final UUID expenseId = UUID.randomUUID();
    private final List<GroupMember> members = List.of(
            new GroupMember(ana, "Ana", "ana@example.com"), new GroupMember(ivo, "Ivo", null));

    @BeforeEach
    void stubs() {
        when(groups.members(groupId)).thenReturn(members);
        when(calculator.calculate(any(SplitRequest.class))).thenAnswer(inv -> {
            SplitRequest r = inv.getArgument(0);
            long each = r.totalCents() / r.inputs().size();
            return r.inputs().stream().map(i -> new Share(i.participantId(), each)).toList();
        });
    }

    private static CreateExpenseRequest.Item item(String name, String category, long cents) {
        return new CreateExpenseRequest.Item(name, category, cents);
    }

    private Expense draft() {
        return Expense.draft(groupId, ana, "Večera", SplitMode.EQUAL,
                BillCategory.fromItems("Račun", List.of(new BillItem("Pizza", null, 3000))),
                List.of(ShareInput.equalShare(ana), ShareInput.equalShare(ivo)));
    }

    private Expense confirmed() {
        Expense e = draft();
        e.confirm(calculator);
        return e;
    }

    private ExpenseEvent publishedEvent() {
        ArgumentCaptor<ExpenseEvent> captor = ArgumentCaptor.forClass(ExpenseEvent.class);
        verify(events).publish(captor.capture());
        return captor.getValue();
    }

    // ------------------------------------------------------------------ create

    @Test
    void create_equalWithoutParticipantsUsesAllMembers_validatesEarly_andPublishesCreated() {
        CreateExpenseRequest request = new CreateExpenseRequest("  Večera ", SplitMode.EQUAL,
                List.of(item("Pizza", "Hrana", 3000), item("Pivo", "  ", 1000)), null);

        Expense created = service.create(ana, groupId, request);

        verify(groups).requireMember(groupId, ana);
        verify(calculator).calculate(any(SplitRequest.class));   // rani neuspjeh: izračun već pri izradi skice
        verify(expenses).insert(created);
        assertEquals("Večera", created.description());
        assertEquals(4000, created.totalCents());
        assertEquals(ExpenseStatus.DRAFT, created.status());
        assertEquals(2, created.inputs().size());
        assertEquals(2, created.bill().children().size());       // kategorija "Hrana" + stavka bez kategorije
        ExpenseEvent event = publishedEvent();
        assertEquals(ExpenseEvent.Type.CREATED, event.type());
        assertEquals("Ana", event.actorName());
        assertEquals(4000, event.totalCents());
    }

    @Test
    void create_withExplicitParticipantsKeepsTheirValues() {
        CreateExpenseRequest request = new CreateExpenseRequest("Najam", SplitMode.RATIO, List.of(item("Najam", null, 1000)),
                List.of(new CreateExpenseRequest.Participant(ana, 1), new CreateExpenseRequest.Participant(ivo, 3)));

        Expense created = service.create(ana, groupId, request);

        assertEquals(List.of(1L, 3L), created.inputs().stream().map(ShareInput::value).toList());
    }

    @Test
    void create_nonEqualModeNeedsParticipants() {
        CreateExpenseRequest request = new CreateExpenseRequest("x", SplitMode.EXACT, List.of(item("a", null, 100)), List.of());

        ApiException e = assertThrows(ApiException.class, () -> service.create(ana, groupId, request));

        assertEquals("PARTICIPANTS_REQUIRED", e.getCode());
        verify(expenses, never()).insert(any(Expense.class));
    }

    @Test
    void create_participantMustBeGroupMember() {
        CreateExpenseRequest request = new CreateExpenseRequest("x", SplitMode.EQUAL, List.of(item("a", null, 100)),
                List.of(new CreateExpenseRequest.Participant(UUID.randomUUID(), 0)));

        ApiException e = assertThrows(ApiException.class, () -> service.create(ana, groupId, request));

        assertEquals("NOT_A_MEMBER", e.getCode());
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void create_failedSplitValidationStopsBeforeSaving() {
        // doThrow(...).when(...) jer when(calculator.calculate(any())) bi pokrenuo postojeći Answer s null argumentom
        doThrow(new SplitInputException("EXACT_SUM_MISMATCH", "Zbroj.")).when(calculator).calculate(any(SplitRequest.class));
        CreateExpenseRequest request = new CreateExpenseRequest("x", SplitMode.EQUAL, List.of(item("a", null, 100)), null);

        assertThrows(SplitInputException.class, () -> service.create(ana, groupId, request));

        verify(expenses, never()).insert(any(Expense.class));
        verify(events, never()).publish(any(ExpenseEvent.class));
    }

    @Test
    void create_nonMemberIsRejectedByGroupService() {
        doThrow(new ApiException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER", "Niste član ove grupe."))
                .when(groups).requireMember(groupId, ivo);
        CreateExpenseRequest request = new CreateExpenseRequest("x", SplitMode.EQUAL, List.of(item("a", null, 100)), null);

        assertThrows(ApiException.class, () -> service.create(ivo, groupId, request));

        verify(expenses, never()).insert(any(Expense.class));
    }

    @Test
    void create_unknownPublisherActorFallsBackToGenericName() {
        CreateExpenseRequest request = new CreateExpenseRequest("x", SplitMode.EQUAL, List.of(item("a", null, 100)), null);
        UUID stranger = UUID.randomUUID();

        service.create(stranger, groupId, request);

        assertEquals("Netko", publishedEvent().actorName());
    }

    // ------------------------------------------------------------------ list / confirm / settle / rename / duplicate

    @Test
    void list_checksMembershipAndReturnsGroupExpenses() {
        List<Expense> all = List.of(draft());
        when(expenses.findByGroup(groupId)).thenReturn(all);

        assertSame(all, service.list(ana, groupId));
        verify(groups).requireMember(groupId, ana);
    }

    @Test
    void confirm_calculatesSharesSavesAndPublishesConfirmed() {
        Expense e = draft();
        when(expenses.findById(expenseId)).thenReturn(Optional.of(e));

        Expense result = service.confirm(ana, expenseId);

        assertEquals(ExpenseStatus.CONFIRMED, result.status());
        assertEquals(2, result.shares().size());
        verify(expenses).update(e);
        assertEquals(ExpenseEvent.Type.CONFIRMED, publishedEvent().type());
    }

    @Test
    void confirm_alreadyConfirmedIs409AndNothingIsSaved() {
        Expense e = confirmed();
        when(expenses.findById(expenseId)).thenReturn(Optional.of(e));

        ApiException ex = assertThrows(ApiException.class, () -> service.confirm(ana, expenseId));

        assertEquals("INVALID_EXPENSE_STATE", ex.getCode());
        verify(expenses, never()).update(any(Expense.class));
        verify(events, never()).publish(any(ExpenseEvent.class));
    }


    @Test
    void settle_confirmedExpenseBecomesSettled() {
        Expense e = confirmed();
        when(expenses.findById(expenseId)).thenReturn(Optional.of(e));

        assertEquals(ExpenseStatus.SETTLED, service.settle(ana, expenseId).status());

        assertEquals(ExpenseEvent.Type.SETTLED, publishedEvent().type());
    }

    @Test
    void settle_draftIsRejected() {
        when(expenses.findById(expenseId)).thenReturn(Optional.of(draft()));

        assertThrows(ApiException.class, () -> service.settle(ana, expenseId));
        verify(expenses, never()).update(any(Expense.class));
    }

    @Test
    void rename_changesDescriptionOfDraftOnly() {
        Expense e = draft();
        when(expenses.findById(expenseId)).thenReturn(Optional.of(e));

        assertEquals("Nova večera", service.rename(ana, expenseId, " Nova večera ").description());
        verify(expenses).update(e);
    }

    @Test
    void rename_confirmedExpenseIsRejected() {
        Expense e = confirmed();
        when(expenses.findById(expenseId)).thenReturn(Optional.of(e));

        assertThrows(ApiException.class, () -> service.rename(ana, expenseId, "Drugo"));
    }


    @Test
    void duplicate_savesDeepCopyAsNewDraft() {
        Expense original = confirmed();
        when(expenses.findById(expenseId)).thenReturn(Optional.of(original));

        Expense copy = service.duplicate(ana, expenseId);

        assertNotSame(original, copy);
        assertEquals(ExpenseStatus.DRAFT, copy.status());
        assertEquals("Večera (kopija)", copy.description());
        verify(expenses).insert(copy);
        assertEquals(ExpenseEvent.Type.CREATED, publishedEvent().type());
    }

    @Test
    void unknownExpenseIs404() {
        when(expenses.findById(expenseId)).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class, () -> service.confirm(ana, expenseId));

        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
        assertEquals("EXPENSE_NOT_FOUND", e.getCode());
    }

    @Test
    void foreignExpenseIsRejectedByMembershipCheck() {
        when(expenses.findById(expenseId)).thenReturn(Optional.of(draft()));
        doThrow(new ApiException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER", "Niste član ove grupe."))
                .when(groups).requireMember(groupId, ivo);

        assertThrows(ApiException.class, () -> service.settle(ivo, expenseId));
    }
}
