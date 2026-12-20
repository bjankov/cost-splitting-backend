package hr.algebra.costsplittingbackend.settlement;

import hr.algebra.costsplittingbackend.expense.Expense;
import hr.algebra.costsplittingbackend.expense.ExpenseRepository;
import hr.algebra.costsplittingbackend.expense.ExpenseStatus;
import hr.algebra.costsplittingbackend.group.GroupMember;
import hr.algebra.costsplittingbackend.group.GroupService;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import hr.algebra.costsplittingbackend.notification.ExpenseEventPublisher;
import hr.algebra.costsplittingbackend.settlement.SettlementReport.MemberBalance;
import hr.algebra.costsplittingbackend.settlement.SettlementReport.TransferView;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/*
 * ======================================================================================
 * OBRAZAC: Facade (Structural)                                   [Developer 4 - Salda]
 * ======================================================================================
 *
 * PROBLEM
 *   Da bi se prikazala salda grupe, treba: provjeriti članstvo, dohvatiti članove, dohvatiti
 *   troškove, odabrati samo potvrđene, izračunati neto salda, pojednostaviti dugove u uplate,
 *   i sve složiti u odgovor s imenima. To je pet podsustava (GroupService, ExpenseRepository,
 *   BalanceCalculator, DebtSimplifier + imena). Kad bi controller sve to sam koordinirao,
 *   bio bi pun logike i ovisan o svim podsustavima, a svaki budući klijent (npr. PDF izvoz)
 *   morao bi ponoviti isti slijed koraka.
 *
 * ZAŠTO BAŠ FACADE
 *   Facade daje JEDNOSTAVNO sučelje (report(), settleAll()) nad složenim podsustavom i
 *   skriva redoslijed i detalje koordinacije. Podsustavi ostaju neovisni i zasebno
 *   testabilni; klijent (SettlementController) ovisi samo o fasadi.
 *   Za razliku od Adaptera, Facade ne prilagođava sučelje nego ga POJEDNOSTAVLJUJE.
 *
 * KAKO RADI
 *   report(userId, groupId):
 *     1. GroupService.requireMember      -> autorizacija
 *     2. ExpenseRepository.findByGroup   -> samo CONFIRMED troškovi
 *     3. BalanceCalculator.compute       -> neto salda
 *     4. DebtSimplifier.simplify         -> uplate
 *     5. pretvorba u SettlementReport s imenima
 *   settleAll(userId, groupId): sve CONFIRMED troškove prebaci u SETTLED (State obrazac
 *     u Expense klasi odlučuje je li prijelaz dopušten), spremi, objavi događaje (Observer).
 *
 * ULOGE:  Facade = ova klasa | Subsystem = GroupService, ExpenseRepository,
 *         BalanceCalculator, DebtSimplifier | Client = SettlementController
 */
@Service
public class SettlementFacade {

    private final GroupService groups;
    private final ExpenseRepository expenses;
    private final BalanceCalculator balances;
    private final DebtSimplifier simplifier;
    private final ExpenseEventPublisher events;

    public SettlementFacade(GroupService groups, ExpenseRepository expenses, BalanceCalculator balances,
                            DebtSimplifier simplifier, ExpenseEventPublisher events) {
        this.groups = groups;
        this.expenses = expenses;
        this.balances = balances;
        this.simplifier = simplifier;
        this.events = events;
    }

    public SettlementReport report(UUID userId, UUID groupId) {
        groups.requireMember(groupId, userId);
        List<GroupMember> members = groups.members(groupId);
        List<Expense> confirmed = confirmedExpenses(groupId);

        Map<UUID, Long> net = balances.compute(
                members.stream().map(GroupMember::userId).toList(), confirmed);
        Map<UUID, String> names = members.stream()
                .collect(Collectors.toMap(GroupMember::userId, GroupMember::fullName));

        List<MemberBalance> memberBalances = members.stream()
                .map(m -> new MemberBalance(m.userId(), m.fullName(), net.getOrDefault(m.userId(), 0L)))
                .toList();
        List<TransferView> transfers = simplifier.simplify(net).stream()
                .map(t -> new TransferView(t.from(), names.getOrDefault(t.from(), "?"),
                        t.to(), names.getOrDefault(t.to(), "?"), t.amountCents()))
                .toList();
        long total = confirmed.stream().mapToLong(Expense::totalCents).sum();
        return new SettlementReport(memberBalances, transfers, total);
    }

    /** "Podmiri sve": svi potvrđeni troškovi grupe postaju podmireni. Vraća koliko ih je podmireno. */
    @Transactional
    public int settleAll(UUID userId, UUID groupId) {
        groups.requireMember(groupId, userId);
        List<GroupMember> members = groups.members(groupId);
        Map<UUID, String> names = members.stream()
                .collect(Collectors.toMap(GroupMember::userId, GroupMember::fullName));
        String actorName = names.getOrDefault(userId, "Netko");

        List<Expense> confirmed = confirmedExpenses(groupId);
        for (Expense expense : confirmed) {
            expense.settle();
            expenses.update(expense);
            events.publish(new ExpenseEvent(ExpenseEvent.Type.SETTLED, expense.id(), groupId, userId,
                    actorName, expense.description(), expense.totalCents()));
        }
        return confirmed.size();
    }

    private List<Expense> confirmedExpenses(UUID groupId) {
        return expenses.findByGroup(groupId).stream()
                .filter(e -> e.status() == ExpenseStatus.CONFIRMED)
                .toList();
    }
}
