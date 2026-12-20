package hr.algebra.costsplittingbackend.settlement;

import static org.junit.jupiter.api.Assertions.*;

import hr.algebra.costsplittingbackend.expense.Expense;
import hr.algebra.costsplittingbackend.expense.bill.BillCategory;
import hr.algebra.costsplittingbackend.expense.bill.BillItem;
import hr.algebra.costsplittingbackend.split.SplitEngine;
import hr.algebra.costsplittingbackend.split.model.ShareInput;
import hr.algebra.costsplittingbackend.split.model.SplitMode;
import hr.algebra.costsplittingbackend.split.rounding.PositionalRemainderRounding;
import hr.algebra.costsplittingbackend.split.strategy.EqualSplitStrategy;
import hr.algebra.costsplittingbackend.split.validation.ExactSumValidator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Podsustavi fasade (Developer 4): BalanceCalculator i DebtSimplifier. */
class SettlementTest {

    private static final UUID GROUP = new UUID(1, 1);
    private static final UUID ANA = new UUID(0, 1);
    private static final UUID IVO = new UUID(0, 2);
    private static final UUID MIA = new UUID(0, 3);

    private final BalanceCalculator calculator = new BalanceCalculator();
    private final DebtSimplifier simplifier = new DebtSimplifier();
    private final SplitEngine engine = new SplitEngine(
            List.of(new EqualSplitStrategy(new PositionalRemainderRounding())), new ExactSumValidator());

    private Expense confirmed(UUID payer, long cents, UUID... participants) {
        List<ShareInput> inputs = java.util.Arrays.stream(participants).map(ShareInput::equalShare).toList();
        Expense e = Expense.draft(GROUP, payer, "t", SplitMode.EQUAL,
                BillCategory.fromItems("Račun", List.of(new BillItem("stavka", null, cents))), inputs);
        e.confirm(engine);
        return e;
    }

    @Test
    void payerIsCreditedAndEveryoneDebitedTheirShare() {
        Map<UUID, Long> net = calculator.compute(List.of(ANA, IVO, MIA), List.of(confirmed(ANA, 3000, ANA, IVO, MIA)));

        assertEquals(2000L, net.get(ANA));   // platila 3000, njezin udio 1000
        assertEquals(-1000L, net.get(IVO));
        assertEquals(-1000L, net.get(MIA));
        assertEquals(0, net.values().stream().mapToLong(Long::longValue).sum());
    }

    @Test
    void balancesAcrossMultipleExpensesNetOut() {
        Map<UUID, Long> net = calculator.compute(List.of(ANA, IVO),
                List.of(confirmed(ANA, 1000, ANA, IVO), confirmed(IVO, 1000, ANA, IVO)));
        assertEquals(0L, net.get(ANA));
        assertEquals(0L, net.get(IVO));
        assertTrue(simplifier.simplify(net).isEmpty());
    }

    @Test
    void membersWithoutExpensesHaveZeroBalance() {
        assertEquals(0L, calculator.compute(List.of(ANA, IVO), List.of()).get(IVO));
    }

    @Test
    void simplifyProducesAtMostNMinusOneTransfersAndSettlesEveryone() {
        Map<UUID, Long> net = new LinkedHashMap<>();
        net.put(ANA, 5000L);
        net.put(IVO, -2000L);
        net.put(MIA, -3000L);

        List<Transfer> transfers = simplifier.simplify(net);

        assertEquals(2, transfers.size());
        Map<UUID, Long> after = new LinkedHashMap<>(net);
        for (Transfer t : transfers) {
            after.merge(t.from(), t.amountCents(), Long::sum);   // dužnik platio -> saldo raste
            after.merge(t.to(), -t.amountCents(), Long::sum);    // vjerovnik primio -> saldo pada
        }
        assertTrue(after.values().stream().allMatch(v -> v == 0));
    }

    @Test
    void simplifyIsDeterministic() {
        Map<UUID, Long> net = new LinkedHashMap<>();
        net.put(ANA, 1000L);
        net.put(IVO, -500L);
        net.put(MIA, -500L);
        assertEquals(simplifier.simplify(net), simplifier.simplify(net));
    }

    @Test
    void simplifyRejectsInconsistentBalances() {
        assertThrows(IllegalStateException.class, () -> simplifier.simplify(Map.of(ANA, 100L, IVO, -50L)));
    }
}
