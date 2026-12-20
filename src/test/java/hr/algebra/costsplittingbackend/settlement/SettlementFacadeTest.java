package hr.algebra.costsplittingbackend.settlement;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.expense.Expense;
import hr.algebra.costsplittingbackend.expense.ExpenseRepository;
import hr.algebra.costsplittingbackend.expense.ExpenseStatus;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.group.GroupMember;
import hr.algebra.costsplittingbackend.group.GroupService;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import hr.algebra.costsplittingbackend.notification.ExpenseEventPublisher;
import hr.algebra.costsplittingbackend.split.model.Share;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

/**
 * UNIT test (Dev 4): SettlementFacade (obrazac Facade). MOCKAJU se svih pet podsustava iza fasade
 * (GroupService, ExpenseRepository, BalanceCalculator, DebtSimplifier, ExpenseEventPublisher) pa se provjerava
 * samo KOORDINACIJA: redoslijed koraka, filtriranje potvrđenih troškova i sastavljanje izvještaja.
 */
class SettlementFacadeTest {

    private final GroupService groups = mock(GroupService.class);
    private final ExpenseRepository expenses = mock(ExpenseRepository.class);
    private final BalanceCalculator balances = mock(BalanceCalculator.class);
    private final DebtSimplifier simplifier = mock(DebtSimplifier.class);
    private final ExpenseEventPublisher events = mock(ExpenseEventPublisher.class);
    private final SettlementFacade facade = new SettlementFacade(groups, expenses, balances, simplifier, events);

    private final UUID groupId = UUID.randomUUID();
    private final UUID ana = UUID.randomUUID();
    private final UUID ivo = UUID.randomUUID();
    private final List<GroupMember> members = List.of(new GroupMember(ana, "Ana", null), new GroupMember(ivo, "Ivo", null));

    private Expense draft(String description) {
        return Expense.draft(groupId, ana, description, SplitMode.EQUAL,
                BillCategory.fromItems("Račun", List.of(new BillItem("a", null, 4000))),
                List.of(ShareInput.equalShare(ana), ShareInput.equalShare(ivo)));
    }

    private Expense confirmed(String description) {
        Expense e = draft(description);
        e.confirm(r -> List.of(new Share(ana, 2000), new Share(ivo, 2000)));
        return e;
    }

    @Test
    void report_usesOnlyConfirmedExpensesAndBuildsNamedReport() {
        Expense confirmed = confirmed("Potvrđen");
        Expense settled = confirmed("Podmiren");
        settled.settle();
        when(groups.members(groupId)).thenReturn(members);
        when(expenses.findByGroup(groupId)).thenReturn(List.of(draft("Skica"), confirmed, settled));
        Map<UUID, Long> net = new LinkedHashMap<>();
        net.put(ana, 2000L);
        net.put(ivo, -2000L);
        when(balances.compute(any(Collection.class), any(List.class))).thenReturn(net);
        when(simplifier.simplify(net)).thenReturn(List.of(new Transfer(ivo, ana, 2000)));

        SettlementReport report = facade.report(ana, groupId);

        verify(groups).requireMember(groupId, ana);
        @SuppressWarnings({"unchecked", "rawtypes"})
        ArgumentCaptor<List<Expense>> used = ArgumentCaptor.forClass((Class) List.class);
        verify(balances).compute(any(Collection.class), used.capture());
        assertEquals(List.of(confirmed), used.getValue());
        assertEquals(4000, report.confirmedTotalCents());
        assertEquals(2000, report.balances().get(0).netCents());
        assertEquals("Ivo", report.balances().get(1).fullName());
        assertEquals(1, report.transfers().size());
        assertEquals("Ivo", report.transfers().get(0).fromName());
        assertEquals("Ana", report.transfers().get(0).toName());
        assertEquals(2000, report.transfers().get(0).amountCents());
    }

    @Test
    void report_memberWithoutBalanceEntryDefaultsToZero() {
        when(groups.members(groupId)).thenReturn(members);
        when(expenses.findByGroup(groupId)).thenReturn(List.of());
        when(balances.compute(any(Collection.class), any(List.class))).thenReturn(Map.of());
        when(simplifier.simplify(Map.of())).thenReturn(List.of());

        SettlementReport report = facade.report(ana, groupId);

        assertEquals(0, report.balances().get(0).netCents());
        assertTrue(report.transfers().isEmpty());
        assertEquals(0, report.confirmedTotalCents());
    }

    @Test
    void report_unknownUserInTransferIsShownAsQuestionMark() {
        UUID stranger = UUID.randomUUID();
        when(groups.members(groupId)).thenReturn(members);
        when(expenses.findByGroup(groupId)).thenReturn(List.of());
        when(balances.compute(any(Collection.class), any(List.class))).thenReturn(Map.of());
        when(simplifier.simplify(Map.of())).thenReturn(List.of(new Transfer(stranger, ana, 100)));

        assertEquals("?", facade.report(ana, groupId).transfers().get(0).fromName());
    }

    @Test
    void report_nonMemberIsRejectedBeforeAnythingElseIsLoaded() {
        doThrow(new ApiException(HttpStatus.FORBIDDEN, "NOT_A_MEMBER", "Niste član ove grupe."))
                .when(groups).requireMember(groupId, ivo);

        assertThrows(ApiException.class, () -> facade.report(ivo, groupId));

        verify(expenses, never()).findByGroup(any(UUID.class));
    }

    @Test
    void settleAll_settlesEveryConfirmedExpense_savesEach_andPublishesOneEventPerExpense() {
        Expense first = confirmed("Prvi");
        Expense second = confirmed("Drugi");
        when(groups.members(groupId)).thenReturn(members);
        when(expenses.findByGroup(groupId)).thenReturn(List.of(first, draft("Skica"), second));

        int settled = facade.settleAll(ana, groupId);

        assertEquals(2, settled);
        assertEquals(ExpenseStatus.SETTLED, first.status());
        assertEquals(ExpenseStatus.SETTLED, second.status());
        verify(expenses).update(first);
        verify(expenses).update(second);
        ArgumentCaptor<ExpenseEvent> captor = ArgumentCaptor.forClass(ExpenseEvent.class);
        verify(events, times(2)).publish(captor.capture());
        assertEquals(ExpenseEvent.Type.SETTLED, captor.getAllValues().get(0).type());
        assertEquals("Ana", captor.getAllValues().get(0).actorName());
    }

    @Test
    void settleAll_withoutConfirmedExpensesDoesNothing() {
        when(groups.members(groupId)).thenReturn(members);
        when(expenses.findByGroup(groupId)).thenReturn(List.of(draft("Skica")));

        assertEquals(0, facade.settleAll(ana, groupId));

        verify(expenses, never()).update(any(Expense.class));
        verify(events, never()).publish(any(ExpenseEvent.class));
    }

    @Test
    void settleAll_unknownActorGetsGenericName() {
        when(groups.members(groupId)).thenReturn(members);
        when(expenses.findByGroup(groupId)).thenReturn(List.of(confirmed("Prvi")));

        facade.settleAll(UUID.randomUUID(), groupId);

        ArgumentCaptor<ExpenseEvent> captor = ArgumentCaptor.forClass(ExpenseEvent.class);
        verify(events).publish(captor.capture());
        assertEquals("Netko", captor.getValue().actorName());
    }
}
