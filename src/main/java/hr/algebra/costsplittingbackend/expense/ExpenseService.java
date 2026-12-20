package hr.algebra.costsplittingbackend.expense;

import hr.algebra.costsplittingbackend.common.ApiException;
import hr.algebra.costsplittingbackend.expense.ExpenseDtos.CreateExpenseRequest;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.group.GroupMember;
import hr.algebra.costsplittingbackend.group.GroupService;
import hr.algebra.costsplittingbackend.notification.ExpenseEvent;
import hr.algebra.costsplittingbackend.notification.ExpenseEventPublisher;
import hr.algebra.costsplittingbackend.split.SplitCalculator;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/*
 * Orkestracija životnog ciklusa troška (Developer 3). Ovdje se povezuju moduli:
 *
 *   GroupService           provjera članstva (autorizacija)
 *   SplitCalculator        izračun podjele (modul Developera 2; zbog @Primary to je
 *                          AuditingSplitCalculator = Decorator)
 *   ExpenseEventPublisher  Subject iz obrasca Observer (Developer 4). Servis NE zna tko
 *                          sluša (obavijesti, audit...) i ne ovisi o notifikacijama.
 *
 * Pravila stanja (smije li se potvrditi/podmiriti/mijenjati) NISU ovdje nego u State
 * klasama; servis samo zove expense.confirm()/settle()/rename().
 */
@Service
public class ExpenseService {

    private final ExpenseRepository expenses;
    private final GroupService groups;
    private final SplitCalculator calculator;
    private final ExpenseEventPublisher events;

    public ExpenseService(ExpenseRepository expenses, GroupService groups,
                          SplitCalculator calculator, ExpenseEventPublisher events) {
        this.expenses = expenses;
        this.groups = groups;
        this.calculator = calculator;
        this.events = events;
    }

    @Transactional
    public Expense create(UUID userId, UUID groupId, CreateExpenseRequest req) {
        groups.requireMember(groupId, userId);
        List<GroupMember> members = groups.members(groupId);

        List<BillItem> items = req.items().stream()
                .map(i -> new BillItem(i.name().trim(), blankToNull(i.category()), i.amountCents()))
                .toList();

        Expense expense = Expense.draft(groupId, userId, req.description(), req.splitMode(),
                BillCategory.fromItems("Račun", items), resolveInputs(req, members));

        // Rani neuspjeh: pokušaj izračuna već pri izradi skice (npr. EXACT zbroj ne štima)
        // da korisnik odmah dobije grešku, a ne tek pri potvrdi. Rezultat se odbacuje.
        calculator.calculate(expense.toSplitRequest());

        expenses.insert(expense);
        publish(ExpenseEvent.Type.CREATED, expense, userId, members);
        return expense;
    }

    public List<Expense> list(UUID userId, UUID groupId) {
        groups.requireMember(groupId, userId);
        return expenses.findByGroup(groupId);
    }

    @Transactional
    public Expense confirm(UUID userId, UUID expenseId) {
        Expense expense = loadForMember(userId, expenseId);
        expense.confirm(calculator);
        expenses.update(expense);
        publish(ExpenseEvent.Type.CONFIRMED, expense, userId, groups.members(expense.groupId()));
        return expense;
    }

    @Transactional
    public Expense settle(UUID userId, UUID expenseId) {
        Expense expense = loadForMember(userId, expenseId);
        expense.settle();
        expenses.update(expense);
        publish(ExpenseEvent.Type.SETTLED, expense, userId, groups.members(expense.groupId()));
        return expense;
    }

    @Transactional
    public Expense rename(UUID userId, UUID expenseId, String description) {
        Expense expense = loadForMember(userId, expenseId);
        expense.rename(description);
        expenses.update(expense);
        return expense;
    }

    /** Prototype: "ponovi trošak" -> duboka kopija kao nova skica. */
    @Transactional
    public Expense duplicate(UUID userId, UUID expenseId) {
        Expense original = loadForMember(userId, expenseId);
        Expense copy = original.copy();
        expenses.insert(copy);
        publish(ExpenseEvent.Type.CREATED, copy, userId, groups.members(copy.groupId()));
        return copy;
    }

    // ------------------------------------------------------------------ pomoćne metode

    private Expense loadForMember(UUID userId, UUID expenseId) {
        Expense expense = expenses.findById(expenseId).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "EXPENSE_NOT_FOUND", "Trošak nije pronađen."));
        groups.requireMember(expense.groupId(), userId);
        return expense;
    }

    private static List<ShareInput> resolveInputs(CreateExpenseRequest req, List<GroupMember> members) {
        boolean none = req.participants() == null || req.participants().isEmpty();
        if (none) {
            if (req.splitMode() != SplitMode.EQUAL) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "PARTICIPANTS_REQUIRED",
                        "Za ovaj način podjele navedite sudionike i vrijednosti.");
            }
            return members.stream().map(m -> ShareInput.equalShare(m.userId())).toList();
        }
        Set<UUID> memberIds = members.stream().map(GroupMember::userId).collect(Collectors.toSet());
        for (var p : req.participants()) {
            if (!memberIds.contains(p.userId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "NOT_A_MEMBER", "Sudionik nije član grupe.");
            }
        }
        return req.participants().stream().map(p -> new ShareInput(p.userId(), p.value())).toList();
    }

    private void publish(ExpenseEvent.Type type, Expense expense, UUID actorId, List<GroupMember> members) {
        String actorName = members.stream().filter(m -> m.userId().equals(actorId))
                .map(GroupMember::fullName).findFirst().orElse("Netko");
        events.publish(new ExpenseEvent(type, expense.id(), expense.groupId(), actorId, actorName,
                expense.description(), expense.totalCents()));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
